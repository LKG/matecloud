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
package vip.mate.shop.order.application.query;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;
import vip.mate.base.exception.BizException;
import vip.mate.shop.coupon.application.command.MemberCouponService;
import vip.mate.shop.order.application.command.OrderService;
import vip.mate.shop.order.domain.adapter.repository.IOrderRepository;
import vip.mate.shop.order.domain.model.aggregate.OrderAggregate;
import vip.mate.shop.order.domain.model.entity.OrderItem;
import vip.mate.shop.product.domain.adapter.repository.IProductRepository;
import vip.mate.shop.product.domain.model.entity.Product;
import vip.mate.shop.types.exception.ShopErrorCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** 订单查询(C端列表/详情/结算试算, 后台列表), 读时惰性超时取消。 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderQueryService {

    private final IOrderRepository orderRepository;
    private final IProductRepository productRepository;
    private final MemberCouponService memberCouponService;
    private final OrderService orderService;

    /** C 端我的订单(status null=全部; 参考截图: 全部/待支付/已完成)。 */
    @Transactional
    public List<OrderView> listMine(String memberId, Integer status) {
        List<OrderAggregate> orders = orderRepository.listByMember(memberId, status);
        orders.forEach(this::lazyExpire);
        return orders.stream().map(o -> OrderView.of(o, true)).toList();
    }

    @Transactional
    public OrderView detail(String memberId, String orderId) {
        OrderAggregate aggregate = orderRepository.findById(orderId);
        if (aggregate == null) {
            throw new BizException(ShopErrorCode.ORDER_NOT_FOUND);
        }
        if (!aggregate.getMemberId().equals(memberId)) {
            throw new BizException(ShopErrorCode.ORDER_NOT_OWNED);
        }
        lazyExpire(aggregate);
        return OrderView.of(aggregate, true);
    }

    /** 后台订单列表(orderNo/memberName 模糊)。 */
    public List<OrderView> listForAdmin(String keyword, Integer status) {
        return orderRepository.listForAdmin(keyword, status).stream()
                .map(o -> OrderView.of(o, false)).toList();
    }

    public OrderView detailForAdmin(String orderId) {
        OrderAggregate aggregate = orderRepository.findById(orderId);
        if (aggregate == null) {
            throw new BizException(ShopErrorCode.ORDER_NOT_FOUND);
        }
        return OrderView.of(aggregate, false);
    }

    /** 结算页: 当前券包对整单的可用性试算(discount=null 表示不可用; 品类后端自行解析)。 */
    public List<CheckoutCoupon> checkoutCoupons(String memberId, BigDecimal totalAmount, List<String> productIds) {
        List<String> categories = productRepository.findByIds(productIds).stream()
                .map(Product::getCategory).filter(c -> c != null && !c.isBlank()).distinct().toList();
        return memberCouponService.mine(memberId, 1).stream()
                .map(mc -> new CheckoutCoupon(mc.getId(), mc.getCode(), mc.getName(),
                        mc.getCouponType(), mc.getDiscount(), mc.getMinAmount(), mc.getMaxDiscount(),
                        mc.getExpireAt(), memberCouponService.trialDiscount(mc, totalAmount, productIds, categories)))
                .toList();
    }

    /** 支付接口直接回订单视图(C 端口径)。 */
    public static OrderQueryService.OrderView viewOf(OrderAggregate aggregate) {
        return OrderView.of(aggregate, true);
    }

    /** 待支付超时 → 惰性取消(退券), 已支付不受影响。 */
    private void lazyExpire(OrderAggregate aggregate) {
        if (aggregate.isPayExpired()) {
            orderService.lazyCancel(aggregate, "支付超时自动取消");
            log.info("[shop] order {} lazy-cancelled on read", aggregate.getOrderNo());
        }
    }

    /** 订单视图(含明细; C 端隐藏会员ID)。 */
    public record OrderView(
            String id,
            String orderNo,
            String memberName,
            Integer productType,
            BigDecimal totalAmount,
            BigDecimal discountAmount,
            BigDecimal payAmount,
            String payType,
            Integer status,
            String statusText,
            String memberCouponId,
            Integer pointsGift,
            LocalDateTime payAt,
            LocalDateTime finishAt,
            LocalDateTime cancelAt,
            String cancelReason,
            LocalDateTime expireAt,
            String remark,
            LocalDateTime createdAt,
            List<ItemView> items) {

        private static final String[] STATUS_TEXTS = {"待支付", "已支付", "已完成", "已取消"};

        static OrderView of(OrderAggregate a, boolean memberSide) {
            return new OrderView(
                    a.getId(), a.getOrderNo(), memberSide ? null : a.getMemberName(),
                    a.getProductType(), a.getTotalAmount(), a.getDiscountAmount(), a.getPayAmount(),
                    a.getPayType(), a.getStatus(),
                    a.getStatus() != null && a.getStatus() >= 0 && a.getStatus() < STATUS_TEXTS.length
                            ? STATUS_TEXTS[a.getStatus()] : null,
                    a.getMemberCouponId(), a.getPointsGift(), a.getPayAt(), a.getFinishAt(),
                    a.getCancelAt(), a.getCancelReason(), a.getExpireAt(), a.getRemark(),
                    a.getCreatedAt(),
                    a.getItems().stream().map(ItemView::of).toList());
        }
    }

    /** 明细快照视图。 */
    public record ItemView(
            String id,
            String productId,
            String productName,
            Integer productType,
            Integer durationDays,
            String coverUrl,
            BigDecimal price,
            Integer quantity,
            BigDecimal subtotal) {

        static ItemView of(OrderItem i) {
            return new ItemView(i.getId(), i.getProductId(), i.getProductName(), i.getProductType(),
                    i.getDurationDays(), i.getCoverUrl(), i.getPrice(), i.getQuantity(), i.getSubtotal());
        }
    }

    /** 结算页券试算行。 */
    public record CheckoutCoupon(
            String memberCouponId,
            String code,
            String name,
            Integer couponType,
            BigDecimal discount,
            BigDecimal minAmount,
            BigDecimal maxDiscount,
            LocalDateTime expireAt,
            BigDecimal trialDiscount) {
    }
}
