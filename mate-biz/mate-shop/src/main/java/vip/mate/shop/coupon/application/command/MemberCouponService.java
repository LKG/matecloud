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
package vip.mate.shop.coupon.application.command;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vip.mate.base.exception.BizException;
import vip.mate.shop.coupon.domain.adapter.repository.ICouponRepository;
import vip.mate.shop.coupon.domain.adapter.repository.IMemberCouponRepository;
import vip.mate.shop.coupon.infrastructure.dao.po.CouponPO;
import vip.mate.shop.coupon.infrastructure.dao.po.MemberCouponPO;
import vip.mate.shop.types.exception.ShopErrorCode;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

/** 会员券实例: 领取/我的券/下单门槛校验/核销/回退。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MemberCouponService {

    private final ICouponRepository couponRepository;
    private final IMemberCouponRepository memberCouponRepository;
    private final ObjectMapper objectMapper;

    /** 领券中心: 可领模板 + 当前会员已领数。 */
    public List<CenterView> center(String memberId) {
        return couponRepository.listReceivable().stream().map(t -> {
            long got = couponRepository.countReceived(t.getId(), memberId);
            boolean canReceive = t.getPerLimit() == null || t.getPerLimit() == 0 || got < t.getPerLimit();
            return new CenterView(t.getId(), t.getName(), t.getTag(), t.getDescText(),
                    t.getCouponType(), t.getDiscount(), t.getMinAmount(), t.getMaxDiscount(),
                    t.getTimeType(), t.getDays(), t.getStartAt(), t.getEndAt(),
                    got, canReceive);
        }).toList();
    }

    /** 用户领取: 时间窗/限领校验 → 原子占量 → 落实例(失败回退占量)。 */
    @Transactional
    public String receive(String memberId, String couponId) {
        CouponPO tpl = couponRepository.findById(couponId);
        if (tpl == null) {
            throw new BizException(ShopErrorCode.COUPON_NOT_FOUND);
        }
        if (!Integer.valueOf(1).equals(tpl.getStatus()) || !Integer.valueOf(0).equals(tpl.getReceiveType())) {
            throw new BizException(ShopErrorCode.COUPON_OFFLINE.getCode(), "该券不支持直接领取");
        }
        LocalDateTime now = LocalDateTime.now();
        if (Integer.valueOf(2).equals(tpl.getTimeType())
                && ((tpl.getStartAt() != null && now.isBefore(tpl.getStartAt()))
                || (tpl.getEndAt() != null && now.isAfter(tpl.getEndAt())))) {
            throw new BizException(ShopErrorCode.COUPON_OFFLINE.getCode(), "不在领取时间窗口内");
        }
        long got = couponRepository.countReceived(couponId, memberId);
        if (tpl.getPerLimit() != null && tpl.getPerLimit() > 0 && got >= tpl.getPerLimit()) {
            throw new BizException(tpl.getPerLimit() == 1
                    ? ShopErrorCode.COUPON_ALREADY_RECEIVED
                    : ShopErrorCode.COUPON_LIMIT_REACHED);
        }
        if (couponRepository.increaseReceived(couponId) == 0) {
            throw new BizException(ShopErrorCode.COUPON_SOLD_OUT);
        }
        MemberCouponPO instance = CouponService.newInstance(tpl, memberId, 1);
        memberCouponRepository.insert(instance);
        return instance.getId();
    }

    /** 我的券包(先惰性过期, status: 1/2/3, null=全部)。 */
    @Transactional
    public List<MemberCouponPO> mine(String memberId, Integer status) {
        int expired = memberCouponRepository.expireOverdue(memberId);
        if (expired > 0) {
            log.debug("[shop] member={} lazy-expired {} coupons", memberId, expired);
        }
        return memberCouponRepository.listByMember(memberId, status);
    }

    /**
     * 下单校验并计算抵扣金额(不核销, 支付时 markUsed)。
     *
     * @param productIds 本单商品ID(判定指定商品券适用范围)
     */
    public BigDecimal assertUsable(String memberId, String memberCouponId,
                                  BigDecimal totalAmount, List<String> productIds) {
        MemberCouponPO mc = memberCouponRepository.findById(memberCouponId);
        if (mc == null || !mc.getMemberId().equals(memberId)) {
            throw new BizException(ShopErrorCode.MEMBER_COUPON_NOT_FOUND);
        }
        if (!Integer.valueOf(1).equals(mc.getStatus())
                || mc.getExpireAt().isBefore(LocalDateTime.now())) {
            throw new BizException(ShopErrorCode.MEMBER_COUPON_NOT_USABLE);
        }
        if (mc.getMinAmount() != null && totalAmount.compareTo(mc.getMinAmount()) < 0) {
            throw new BizException(ShopErrorCode.MEMBER_COUPON_BELOW_MIN);
        }
        if (!scopeMatched(mc, productIds)) {
            throw new BizException(ShopErrorCode.MEMBER_COUPON_NOT_USABLE.getCode(), "该券不适用于本单商品");
        }
        return calcDiscount(mc, totalAmount);
    }

    /** 券在本单是否可用 + 预计抵扣(结算页候选列表用, 不抛异常; null=不可用)。 */
    public BigDecimal trialDiscount(MemberCouponPO mc, BigDecimal totalAmount, List<String> productIds) {
        boolean ok = Integer.valueOf(1).equals(mc.getStatus())
                && mc.getExpireAt().isAfter(LocalDateTime.now())
                && (mc.getMinAmount() == null || totalAmount.compareTo(mc.getMinAmount()) >= 0)
                && scopeMatched(mc, productIds);
        return ok ? calcDiscount(mc, totalAmount) : null;
    }

    /** 支付核销: 1→2 原子; 返回 false 表示并发下已被使用。 */
    @Transactional
    public boolean markUsed(String memberCouponId, String orderId) {
        return memberCouponRepository.markUsed(memberCouponId, orderId) > 0;
    }

    /** 订单取消回退: 2→1。 */
    @Transactional
    public void release(String memberCouponId) {
        memberCouponRepository.release(memberCouponId);
    }

    // ---- 内部计算 ----

    /** 满减=min(面值, 总额); 折扣=总额*(10-率)/10, 受 max_discount 封顶。 */
    private static BigDecimal calcDiscount(MemberCouponPO mc, BigDecimal totalAmount) {
        BigDecimal d = Integer.valueOf(2).equals(mc.getCouponType())
                ? totalAmount.multiply(BigDecimal.TEN.subtract(mc.getDiscount()))
                .divide(BigDecimal.TEN, 2, RoundingMode.HALF_UP)
                : mc.getDiscount();
        if (mc.getMaxDiscount() != null && d.compareTo(mc.getMaxDiscount()) > 0) {
            d = mc.getMaxDiscount();
        }
        return d.min(totalAmount).max(BigDecimal.ZERO);
    }

    /** scope=0 全场可用; scope=1 需本单命中任一范围商品。 */
    private boolean scopeMatched(MemberCouponPO mc, List<String> productIds) {
        if (!Integer.valueOf(1).equals(mc.getScope())) {
            return true;
        }
        List<String> scopeIds = parseIds(mc.getScopeValues());
        return scopeIds.stream().anyMatch(productIds::contains);
    }

    private List<String> parseIds(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {
            });
        } catch (Exception e) {
            log.warn("[shop] bad scope_values json: {}", json, e);
            return List.of();
        }
    }

    /** 领券中心视图。 */
    public record CenterView(
            String id,
            String name,
            String tag,
            String descText,
            Integer couponType,
            BigDecimal discount,
            BigDecimal minAmount,
            BigDecimal maxDiscount,
            Integer timeType,
            Integer days,
            LocalDateTime startAt,
            LocalDateTime endAt,
            long receivedByMe,
            boolean canReceive) {
    }
}
