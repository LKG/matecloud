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
package vip.mate.member.member.domain.model.aggregate;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import vip.mate.base.exception.BizException;
import vip.mate.member.member.domain.model.entity.Member;
import vip.mate.member.types.exception.MemberErrorCode;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 会员聚合根 — 状态迁移与点数变动只能经由聚合方法, 保证不变式:
 * 冻结/注销不可登录、积分不可为负、成长值只增。
 */
@Getter
@RequiredArgsConstructor(staticName = "of")
public class MemberAggregate {

    public static final int STATUS_NORMAL = 1;
    public static final int STATUS_FROZEN = 2;
    public static final int STATUS_CANCELLED = 3;

    private final Member member;

    /** 注册初始态: 正常/0点/默认等级由调用方设置 */
    public static MemberAggregate register(Member member) {
        member.setStatus(STATUS_NORMAL);
        member.setPoints(0);
        member.setGrowth(0);
        member.setContinuousSignDays(0);
        member.setTotalSignDays(0);
        member.setPwdAlgo("BCRYPT");
        member.setRequirePwdChange(0);
        return of(member);
    }

    public void assertLoginable() {
        Integer status = member.getStatus();
        if (status != null && status == STATUS_FROZEN) {
            throw new BizException(MemberErrorCode.MEMBER_FROZEN);
        }
        if (status != null && status == STATUS_CANCELLED) {
            throw new BizException(MemberErrorCode.MEMBER_CANCELLED);
        }
    }

    public void touchLogin() {
        member.setLastLoginAt(LocalDateTime.now());
    }

    /** 是否为待升级的历史 MD5 账号。 */
    public boolean isLegacyMd5() {
        return "MD5".equalsIgnoreCase(member.getPwdAlgo());
    }

    /** 是否要求下次登录强制改密。 */
    public boolean pwdChangeRequired() {
        return member.getRequirePwdChange() != null && member.getRequirePwdChange() == 1;
    }

    /**
     * 首登成功: 把历史 MD5 覆写为 BCrypt、清空 salt、置 algo=BCRYPT。
     * 注: 不触碰 require_pwd_change 策略标记(技术升级 != 用户已改密), 是否强制改密由登录返回位驱动。
     */
    public void upgradeToBcrypt(String bcryptHash) {
        member.setPassword(bcryptHash);
        member.setPwdAlgo("BCRYPT");
        member.setPwdSalt(null);
    }

    /** 直接设置 BCrypt 密码(改密), 并清除强制改密标记。 */
    public void changePassword(String bcryptHash) {
        member.setPassword(bcryptHash);
        member.setPwdAlgo("BCRYPT");
        member.setPwdSalt(null);
        member.setRequirePwdChange(0);
    }

    /** 后台标记/解除"下次登录强制改密"。 */
    public void markRequirePwdChange(boolean required) {
        member.setRequirePwdChange(required ? 1 : 0);
    }

    public void freeze() {
        member.setStatus(STATUS_FROZEN);
    }

    public void unfreeze() {
        member.setStatus(STATUS_NORMAL);
    }

    /** 积分增减; 余额不允许为负 */
    public int applyPoints(int delta) {
        int after = member.getPoints() + delta;
        if (after < 0) {
            throw new BizException(MemberErrorCode.POINTS_INSUFFICIENT);
        }
        member.setPoints(after);
        return after;
    }

    /** 成长值累计(允许负向修正但不低于0); 返回变动后值供等级判定 */
    public int applyGrowth(int delta) {
        int after = Math.max(0, member.getGrowth() + delta);
        member.setGrowth(after);
        return after;
    }

    public void upgradeLevel(String levelId, String levelName) {
        member.setLevelId(levelId);
        member.setLevelName(levelName);
    }

    /** 签到落地: 昨日连签则 +1, 否则重置为 1 */
    public void recordSignIn(LocalDate today, int pointsGain) {
        LocalDate last = member.getLastSignInDate();
        int continuous = (last != null && last.equals(today.minusDays(1)))
                ? member.getContinuousSignDays() + 1
                : 1;
        member.setLastSignInDate(today);
        member.setContinuousSignDays(continuous);
        member.setTotalSignDays(member.getTotalSignDays() + 1);
        applyPoints(pointsGain);
    }

    /** 补签卡到账(购买履约/积分兑换)。 */
    public void addMakeupCards(int count) {
        if (count <= 0) {
            throw new BizException(MemberErrorCode.CHANGE_POINTS_EMPTY.getCode(), "补签卡数量须大于0");
        }
        int now = member.getMakeupCards() == null ? 0 : member.getMakeupCards();
        member.setMakeupCards(now + count);
    }

    /**
     * 补签落地: 消耗 1 张卡, 回填历史签到日。
     * 不产生积分/成长值; 连签数与最近签到日由调用方基于全量记录重算后传入。
     */
    public void recordMakeUp(LocalDate signDate, int continuous, int cardCost) {
        int now = member.getMakeupCards() == null ? 0 : member.getMakeupCards();
        if (now < cardCost) {
            throw new BizException(MemberErrorCode.MAKEUP_CARD_INSUFFICIENT);
        }
        member.setMakeupCards(now - cardCost);
        if (member.getLastSignInDate() == null || signDate.isAfter(member.getLastSignInDate())) {
            member.setLastSignInDate(signDate);
        }
        member.setContinuousSignDays(Math.max(continuous, 1));
        member.setTotalSignDays(member.getTotalSignDays() + 1);
    }
}
