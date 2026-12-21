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
package vip.mate.member.member.application.command;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vip.mate.base.exception.BizException;
import vip.mate.member.level.application.command.PointsService;
import vip.mate.member.level.infrastructure.dao.po.PointsLogPO;
import vip.mate.member.member.domain.adapter.repository.IMemberRepository;
import vip.mate.member.member.domain.model.aggregate.MemberAggregate;
import vip.mate.member.member.domain.model.entity.Member;
import vip.mate.member.types.exception.MemberErrorCode;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

/**
 * 会员 VIP 权益单一入口 — 供 mate-shop 订单履约(RPC/Local adapter)与后台管理调用。
 *
 * <p>续期语义: vip_expire_at = max(now, 现值) + days；历史导入的 is_vip=1 且
 * vip_expire_at=NULL 视为长期 VIP, 一旦商城续期即转为显式到期时间。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MemberVipService {

    private final IMemberRepository memberRepository;
    private final PointsService pointsService;

    /** 补签卡积分兑换价(张)。 */
    @Value("${mate.member.makeup-card.points:200}")
    private int makeupCardPoints;

    /** 开通/续期 VIP。days 必须为正。 */
    @Transactional
    public LocalDateTime grantVip(String memberId, int days, String source) {
        if (days <= 0) {
            throw new BizException("MEMA001", "续期天数须大于0");
        }
        MemberAggregate aggregate = requireMember(memberId);
        Member member = aggregate.getMember();
        LocalDateTime base = member.getVipExpireAt();
        // 历史长期 VIP(NULL) 或已过期 → 从现在起算; 未过期 → 在到期时间上叠加
        LocalDateTime from = (base == null || base.isBefore(LocalDateTime.now()))
                ? LocalDateTime.now() : base;
        LocalDateTime expireAt = from.plusDays(days);
        member.setIsVip(1);
        member.setVipExpireAt(expireAt);
        memberRepository.update(aggregate);
        log.info("[member-vip] grant vip memberId={} days={} expireAt={} source={}",
                memberId, days, expireAt, source);
        return expireAt;
    }

    /** 后台直接设置到期时间; null/过去时间 → 清除 VIP。 */
    @Transactional
    public void setVipExpire(String memberId, String expireAtIso) {
        MemberAggregate aggregate = requireMember(memberId);
        Member member = aggregate.getMember();
        if (expireAtIso == null || expireAtIso.isBlank()) {
            member.setIsVip(0);
            member.setVipExpireAt(null);
        } else {
            LocalDateTime expireAt;
            try {
                expireAt = LocalDateTime.parse(expireAtIso);
            } catch (DateTimeParseException e) {
                throw new BizException("MEMA001", "到期时间格式应为 yyyy-MM-ddTHH:mm:ss");
            }
            member.setVipExpireAt(expireAt);
            member.setIsVip(expireAt.isAfter(LocalDateTime.now()) ? 1 : 0);
        }
        memberRepository.update(aggregate);
        log.info("[member-vip] set vip memberId={} expireAt={}", memberId, expireAtIso);
    }

    /** 商城购物赠积分(change_type=2), 复用积分单一入口保证流水一致。 */
    @Transactional
    public void giftPoints(String memberId, int points, String sourceId, String remark) {
        if (points <= 0) {
            return;
        }
        pointsService.change(memberId, points, 2, sourceId, remark, null);
    }

    /** 发放补签卡(商城 benefit_key=makeup_card 订单履约)。 */
    @Transactional
    public void grantMakeupCards(String memberId, int count, String source) {
        MemberAggregate aggregate = requireMember(memberId);
        aggregate.addMakeupCards(count);
        memberRepository.update(aggregate);
        log.info("[member-vip] grant makeup cards memberId={} count={} source={}", memberId, count, source);
    }

    /** 积分兑换补签卡: 扣积分(change_type=6) + 到账同事务。 */
    @Transactional
    public MakeupExchangeResult exchangeMakeupCard(String memberId) {
        pointsService.change(memberId, -makeupCardPoints, PointsLogPO.TYPE_EXCHANGE,
                null, "兑换补签卡 x1", null);
        MemberAggregate aggregate = requireMember(memberId);
        aggregate.addMakeupCards(1);
        memberRepository.update(aggregate);
        Member m = aggregate.getMember();
        log.info("[member-vip] exchange makeup card memberId={} cost={} cards={}",
                memberId, makeupCardPoints, m.getMakeupCards());
        return new MakeupExchangeResult(1, makeupCardPoints, m.getPoints(), m.getMakeupCards());
    }

    /** 兑换结果: 到账张数/消耗积分/积分余额/补签卡余量。 */
    public record MakeupExchangeResult(int cards, int costPoints, int pointsBalance, int makeupCards) {
    }

    private MemberAggregate requireMember(String memberId) {
        MemberAggregate aggregate = memberRepository.findById(memberId);
        if (aggregate == null) {
            throw new BizException(MemberErrorCode.MEMBER_NOT_FOUND);
        }
        return aggregate;
    }
}
