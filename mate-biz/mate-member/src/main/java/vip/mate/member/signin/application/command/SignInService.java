/*
 * Copyright (c) 2024-2026 Beijing Daotiandi Technology Co., Ltd.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package vip.mate.member.signin.application.command;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vip.mate.base.exception.BizException;
import vip.mate.member.level.application.command.GrowthService;
import vip.mate.member.level.domain.model.entity.MemberLevel;
import vip.mate.member.level.infrastructure.dao.GrowthLogDao;
import vip.mate.member.level.infrastructure.dao.PointsLogDao;
import vip.mate.member.level.infrastructure.dao.po.GrowthLogPO;
import vip.mate.member.level.infrastructure.dao.po.PointsLogPO;
import vip.mate.member.member.domain.adapter.repository.IMemberRepository;
import vip.mate.member.member.domain.model.aggregate.MemberAggregate;
import vip.mate.member.member.domain.model.entity.Member;
import vip.mate.member.signin.infrastructure.dao.SignInDao;
import vip.mate.member.signin.infrastructure.dao.SignInRuleDao;
import vip.mate.member.signin.infrastructure.dao.po.SignInPO;
import vip.mate.member.signin.infrastructure.dao.po.SignInRulePO;
import vip.mate.member.types.exception.MemberErrorCode;
import vip.mate.starter.lock.DistributedLock;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * 每日签到单一入口 — 连签判定 + 阶梯奖励 + 积分/成长值/等级联动, 全部在同一事务内。
 *
 * <p>并发双保险: {@link DistributedLock} 拦住同一会员的重复点击, DB 的
 * {@code UNIQUE(member_id, sign_date)} 兜住极端情况下的二次写入。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class SignInService {

    private final IMemberRepository memberRepository;
    private final SignInDao signInDao;
    private final SignInRuleDao signInRuleDao;
    private final PointsLogDao pointsLogDao;
    private final GrowthLogDao growthLogDao;
    private final GrowthService growthService;

    @Value("${mate.member.sign-in.base-points:5}")
    private int basePoints;

    @Value("${mate.member.sign-in.base-growth:5}")
    private int baseGrowth;

    @Transactional
    @DistributedLock(name = "'member:signin:' + #memberId", waitTime = 1)
    public SignInResult signIn(String memberId) {
        MemberAggregate aggregate = memberRepository.findById(memberId);
        if (aggregate == null) {
            throw new BizException(MemberErrorCode.MEMBER_NOT_FOUND);
        }
        Member member = aggregate.getMember();
        LocalDate today = LocalDate.now();

        // 1. 今日已签到守卫 (DB 唯一键之外再显式提示 MEMB010)
        if (today.equals(member.getLastSignInDate())
                || signInDao.selectCount(new LambdaQueryWrapper<SignInPO>()
                .eq(SignInPO::getMemberId, memberId)
                .eq(SignInPO::getSignDate, today)) > 0) {
            throw new BizException(MemberErrorCode.ALREADY_SIGNED_TODAY);
        }

        // 2. 连签天数: 昨日签过则 +1, 否则重置为 1
        LocalDate last = member.getLastSignInDate();
        int continuous = (last != null && last.equals(today.minusDays(1)))
                ? member.getContinuousSignDays() + 1
                : 1;

        // 3. 阶梯奖励: 取"门槛 ≤ 当前连签"中门槛最高的一条 bonus
        int bonus = pickBonus(continuous);
        int pointsGain = basePoints + bonus;

        // 4. 落地签到态(含积分增加)
        aggregate.recordSignIn(today, pointsGain);
        int pointsAfter = member.getPoints();

        // 5. 成长值增加 + 自动定级
        int growthAfter = aggregate.applyGrowth(baseGrowth);
        MemberLevel target = growthService.resolveLevel(growthAfter);
        boolean upgraded = target != null && !Objects.equals(target.getId(), member.getLevelId());
        if (upgraded) {
            aggregate.upgradeLevel(target.getId(), target.getName());
        }

        // 6. 写签到记录 (回填雪花 id 供流水 sourceId 引用)
        SignInPO signIn = new SignInPO();
        signIn.setMemberId(memberId);
        signIn.setMemberName(member.getNickname());
        signIn.setSignDate(today);
        signIn.setPoints(pointsGain);
        signIn.setContinuousDays(continuous);
        signIn.setRewardBonus(bonus);
        signInDao.insert(signIn);

        // 7. 积分/成长值流水(仅追加), balance_after 与聚合终态对账一致
        PointsLogPO pointsLog = new PointsLogPO();
        pointsLog.setMemberId(memberId);
        pointsLog.setMemberName(member.getNickname());
        pointsLog.setChangeType(PointsLogPO.TYPE_SIGN_IN);
        pointsLog.setChangePoints(pointsGain);
        pointsLog.setBalanceAfter(pointsAfter);
        pointsLog.setSourceId(signIn.getId());
        pointsLog.setRemark("每日签到(连签" + continuous + "天)");
        pointsLogDao.insert(pointsLog);

        GrowthLogPO growthLog = new GrowthLogPO();
        growthLog.setMemberId(memberId);
        growthLog.setMemberName(member.getNickname());
        growthLog.setChangeType(GrowthLogPO.TYPE_SIGN_IN);
        growthLog.setChangeGrowth(baseGrowth);
        growthLog.setBalanceAfter(growthAfter);
        growthLog.setSourceId(signIn.getId());
        growthLog.setRemark("每日签到");
        growthLogDao.insert(growthLog);

        memberRepository.update(aggregate);
        log.info("[member] 签到成功 memberId={} 连签={}天 积分+{} bonus={}", memberId, continuous, pointsGain, bonus);

        return new SignInResult(today, continuous, member.getTotalSignDays(), basePoints, bonus,
                pointsGain, pointsAfter, growthAfter, upgraded,
                target == null ? member.getLevelName() : target.getName());
    }

    private int pickBonus(int continuous) {
        List<SignInRulePO> rules = signInRuleDao.selectList(new LambdaQueryWrapper<SignInRulePO>()
                .le(SignInRulePO::getContinuousDays, continuous)
                .orderByDesc(SignInRulePO::getContinuousDays));
        return rules.stream().findFirst().map(SignInRulePO::getRewardBonus).orElse(0);
    }

    /**
     * 补签: 消耗 1 张补签卡回填本月漏签日, 不产生积分/成长值。
     *
     * <p>补签后基于全量记录重算"以最近签到日为终点"的连签数, 保证
     * continuous_sign_days / last_sign_in_date 与签到流水一致(补卡不断档)。
     */
    @Transactional
    @DistributedLock(name = "'member:signin:' + #memberId", waitTime = 1)
    public SignInResult makeUpSignIn(String memberId, LocalDate date) {
        MemberAggregate aggregate = memberRepository.findById(memberId);
        if (aggregate == null) {
            throw new BizException(MemberErrorCode.MEMBER_NOT_FOUND);
        }
        Member member = aggregate.getMember();
        LocalDate today = LocalDate.now();

        // 1. 仅允许补签本月内、今天之前的日期
        if (date == null || !date.isBefore(today) || !YearMonth.from(date).equals(YearMonth.from(today))) {
            throw new BizException(MemberErrorCode.MAKEUP_DATE_INVALID);
        }
        // 2. 该日已有记录(正常签到或此前补签)不可重复
        if (signInDao.selectCount(new LambdaQueryWrapper<SignInPO>()
                .eq(SignInPO::getMemberId, memberId)
                .eq(SignInPO::getSignDate, date)) > 0) {
            throw new BizException(MemberErrorCode.ALREADY_SIGNED_DAY);
        }

        // 3. 重算连签: 近 120 天记录 + 本次补签日, 从最近签到日向前数连续天数
        Set<LocalDate> dates = new HashSet<>();
        signInDao.selectList(new LambdaQueryWrapper<SignInPO>()
                        .select(SignInPO::getSignDate)
                        .eq(SignInPO::getMemberId, memberId)
                        .ge(SignInPO::getSignDate, today.minusDays(120)))
                .forEach(p -> dates.add(p.getSignDate()));
        dates.add(date);
        LocalDate latest = dates.stream().max(LocalDate::compareTo).orElse(date);
        int continuous = 0;
        for (LocalDate c = latest; dates.contains(c); c = c.minusDays(1)) {
            continuous++;
        }

        // 4. 聚合内扣卡 + 签到态回写(不足抛 MAKEUP_CARD_INSUFFICIENT)
        aggregate.recordMakeUp(date, continuous, 1);

        SignInPO signIn = new SignInPO();
        signIn.setMemberId(memberId);
        signIn.setMemberName(member.getNickname());
        signIn.setSignDate(date);
        signIn.setPoints(0);
        signIn.setContinuousDays(continuous);
        signIn.setRewardBonus(0);
        signIn.setIsMakeup(1);
        signInDao.insert(signIn);

        memberRepository.update(aggregate);
        log.info("[member] 补签成功 memberId={} date={} 重算连签={}天 余卡={}",
                memberId, date, continuous, member.getMakeupCards());

        return new SignInResult(date, continuous, member.getTotalSignDays(), 0, 0,
                0, member.getPoints(), member.getGrowth(), false, member.getLevelName());
    }

    /** C 端日历卡: 某自然月内我的签到日列表(日期/当日积分/连签天数/是否补签)。 */
    public List<SignInDay> monthDays(String memberId, YearMonth ym) {
        return signInDao.selectList(new LambdaQueryWrapper<SignInPO>()
                        .eq(SignInPO::getMemberId, memberId)
                        .ge(SignInPO::getSignDate, ym.atDay(1))
                        .le(SignInPO::getSignDate, ym.atEndOfMonth())
                        .orderByAsc(SignInPO::getSignDate))
                .stream()
                .map(p -> new SignInDay(p.getSignDate(), p.getPoints(), p.getContinuousDays(), p.getIsMakeup()))
                .toList();
    }

    /** 日历卡单日条目。 */
    public record SignInDay(LocalDate date, Integer points, Integer continuousDays, Integer isMakeup) {
    }

    /** 签到结果明细。 */
    public record SignInResult(
            LocalDate signDate,
            int continuousDays,
            int totalSignDays,
            int basePoints,
            int rewardBonus,
            int pointsGain,
            int pointsBalance,
            int growthBalance,
            boolean upgraded,
            String levelName) {
    }
}
