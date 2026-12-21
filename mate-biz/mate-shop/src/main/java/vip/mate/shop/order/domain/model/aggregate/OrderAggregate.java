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
package vip.mate.shop.order.domain.model.aggregate;

import lombok.Builder;
import lombok.Data;
import vip.mate.base.exception.BizException;
import vip.mate.shop.order.domain.model.entity.OrderItem;
import vip.mate.shop.types.exception.ShopErrorCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 订单聚合根 — 状态机唯一入口。
 *
 * <p>0=待支付 1=已支付 2=已完成 3=已取消。超时惰性取消(参考 litemall 103)：
 * 无定时任务，读/支付时发现 expire_at 已过即按取消处理。
 */
@Data
@Builder
public class OrderAggregate {

    private String id;
    private String orderNo;
    private String memberId;
    private String memberName;
    /** 首商品类型冗余(1=会员订单) */
    private Integer productType;
    private BigDecimal totalAmount;
    private BigDecimal discountAmount;
    private BigDecimal payAmount;
    private String payType;
    private String tradeNo;
    private Integer status;
    private String memberCouponId;
    private Integer pointsGift;
    private LocalDateTime payAt;
    private LocalDateTime finishAt;
    private LocalDateTime cancelAt;
    private String cancelReason;
    private LocalDateTime expireAt;
    private String remark;
    private LocalDateTime createdAt;
    private List<OrderItem> items;

    public static final int STATUS_PENDING = 0;
    public static final int STATUS_PAID = 1;
    public static final int STATUS_FINISHED = 2;
    public static final int STATUS_CANCELLED = 3;

    private static final DateTimeFormatter ORDER_NO_FMT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    /** 工厂: 校验金额并生成订单号/超时时间, 初始待支付。 */
    public static OrderAggregate create(String memberId, String memberName, List<OrderItem> items,
                                        BigDecimal discountAmount, String memberCouponId,
                                        Integer pointsGift, String remark, int payExpireMinutes) {
        BigDecimal total = items.stream().map(OrderItem::getSubtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal discount = discountAmount == null ? BigDecimal.ZERO : discountAmount;
        if (discount.compareTo(total) > 0) {
            discount = total;
        }
        return OrderAggregate.builder()
                .orderNo(ORDER_NO_FMT.format(LocalDateTime.now())
                        + ThreadLocalRandom.current().nextInt(1000, 10000))
                .memberId(memberId)
                .memberName(memberName)
                .productType(items.get(0).getProductType())
                .totalAmount(total)
                .discountAmount(discount)
                .payAmount(total.subtract(discount))
                .status(STATUS_PENDING)
                .memberCouponId(memberCouponId)
                .pointsGift(pointsGift == null ? 0 : pointsGift)
                .remark(remark)
                .expireAt(LocalDateTime.now().plusMinutes(payExpireMinutes))
                .items(items)
                .build();
    }

    /** 支付成功: 待支付→已支付; 无实物商品则直接完成(虚拟/会员即买即发)。 */
    public void markPaid(String payType, String tradeNo) {
        requireStatus(STATUS_PENDING, ShopErrorCode.ORDER_STATUS_INVALID);
        if (isPayExpired()) {
            throw new BizException(ShopErrorCode.ORDER_EXPIRED);
        }
        this.payType = payType;
        this.tradeNo = tradeNo;
        this.payAt = LocalDateTime.now();
        this.status = hasPhysical() ? STATUS_PAID : STATUS_FINISHED;
        if (this.status == STATUS_FINISHED) {
            this.finishAt = LocalDateTime.now();
        }
    }

    /** 后台发货(实物预留): 已支付→已完成。 */
    public void ship() {
        requireStatus(STATUS_PAID, ShopErrorCode.ORDER_STATUS_INVALID);
        this.status = STATUS_FINISHED;
        this.finishAt = LocalDateTime.now();
    }

    /** 取消: 待支付/已支付→已取消(支付后取消即退款, mock 直接置状态)。 */
    public void cancel(String reason) {
        if (status != STATUS_PENDING && status != STATUS_PAID) {
            throw new BizException(ShopErrorCode.ORDER_STATUS_INVALID);
        }
        this.status = STATUS_CANCELLED;
        this.cancelAt = LocalDateTime.now();
        this.cancelReason = reason;
    }

    /** 待支付且已过支付时限(惰性取消判定)。 */
    public boolean isPayExpired() {
        return status == STATUS_PENDING
                && expireAt != null && expireAt.isBefore(LocalDateTime.now());
    }

    public boolean paid() {
        return status == STATUS_PAID || status == STATUS_FINISHED;
    }

    /** 本单应开通的会员总天数。 */
    public int totalVipDays() {
        return items == null ? 0 : items.stream().mapToInt(OrderItem::vipDays).sum();
    }

    private boolean hasPhysical() {
        return items != null && items.stream()
                .anyMatch(i -> Integer.valueOf(3).equals(i.getProductType()));
    }

    private void requireStatus(int expected, ShopErrorCode code) {
        if (status == null || status != expected) {
            throw new BizException(code);
        }
    }
}
