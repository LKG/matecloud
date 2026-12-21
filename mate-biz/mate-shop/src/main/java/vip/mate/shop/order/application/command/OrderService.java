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
package vip.mate.shop.order.application.command;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vip.mate.base.exception.BizException;
import vip.mate.shop.cart.domain.adapter.repository.ICartRepository;
import vip.mate.shop.coupon.application.command.MemberCouponService;
import vip.mate.shop.order.domain.adapter.port.MemberVipPort;
import vip.mate.shop.order.domain.adapter.port.PaymentPort;
import vip.mate.shop.order.domain.adapter.repository.IOrderRepository;
import vip.mate.shop.order.domain.model.aggregate.OrderAggregate;
import vip.mate.shop.order.domain.model.entity.OrderItem;
import vip.mate.shop.product.domain.adapter.repository.IProductRepository;
import vip.mate.shop.product.domain.model.entity.Product;
import vip.mate.shop.types.exception.ShopErrorCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 订单编排: 下单(购物车/直购) → 模拟支付 → 履约(开VIP/核销券/赠积分/加销量)。
 *
 * <p>超时惰性取消: 无定时任务, pay/cancel/get 时发现 expire_at 已过自动取消并退券。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    /** 支付时限(分钟) */
    private static final int PAY_EXPIRE_MINUTES = 30;

    private final IOrderRepository orderRepository;
    private final IProductRepository productRepository;
    private final ICartRepository cartRepository;
    private final MemberCouponService memberCouponService;
    private final PaymentPort paymentPort;
    private final MemberVipPort memberVipPort;

    /**
     * 下单。items 非空=直接购买; 否则取购物车勾选行(fromCart=true 下单成功后清行)。
     */
    @Transactional
    public OrderResult create(String memberId, List<OrderItemCommand> items, String memberCouponId,
                              String remark) {
        boolean fromCart = items == null || items.isEmpty();
        List<OrderItemCommand> lines = fromCart
                ? cartRepository.listByMember(memberId).stream()
                .filter(c -> Integer.valueOf(1).equals(c.getSelected()))
                .map(c -> new OrderItemCommand(c.getProductId(), c.getQuantity())).toList()
                : items;
        if (lines.isEmpty()) {
            throw new BizException(fromCart ? ShopErrorCode.CART_EMPTY : ShopErrorCode.ORDER_ITEMS_EMPTY);
        }

        Map<String, Product> products = productRepository
                .findByIds(lines.stream().map(OrderItemCommand::productId).distinct().toList()).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        BigDecimal pointsGift = BigDecimal.ZERO;
        List<OrderItem> orderItems = new ArrayList<>(lines.size());
        for (OrderItemCommand line : lines) {
            Product p = products.get(line.productId());
            if (p == null) {
                throw new BizException(ShopErrorCode.PRODUCT_NOT_FOUND);
            }
            if (!p.onSale()) {
                throw new BizException(ShopErrorCode.PRODUCT_OFF_SHELF);
            }
            int qty = line.quantity() == null || line.quantity() < 1 ? 1 : Math.min(line.quantity(), 999);
            orderItems.add(OrderItem.builder()
                    .productId(p.getId())
                    .productName(p.getName())
                    .productType(p.getType())
                    .durationDays(p.getDurationDays())
                    .coverUrl(p.getCoverUrl())
                    .price(p.getPrice())
                    .quantity(qty)
                    .subtotal(p.getPrice().multiply(BigDecimal.valueOf(qty)))
                    .build());
            pointsGift = pointsGift.add(BigDecimal.valueOf(
                    p.getPointsGift() == null ? 0 : p.getPointsGift() * (long) qty));
        }
        List<String> productIds = orderItems.stream().map(OrderItem::getProductId).toList();
        List<String> categories = products.values().stream()
                .map(Product::getCategory).filter(c -> c != null && !c.isBlank()).distinct().toList();

        BigDecimal discount = memberCouponId == null || memberCouponId.isBlank()
                ? BigDecimal.ZERO
                : memberCouponService.assertUsable(memberId, memberCouponId,
                orderItems.stream().map(OrderItem::getSubtotal).reduce(BigDecimal.ZERO, BigDecimal::add),
                productIds, categories);

        OrderAggregate aggregate = OrderAggregate.create(memberId,
                memberVipPort.memberName(memberId), orderItems,
                discount, memberCouponId == null || memberCouponId.isBlank() ? null : memberCouponId,
                pointsGift.intValue(), remark, PAY_EXPIRE_MINUTES);
        String orderId = orderRepository.save(aggregate);

        if (fromCart) {
            cartRepository.deleteByMemberAndProducts(memberId, productIds);
        }
        log.info("[shop] order created id={} orderNo={} member={} payAmount={}",
                orderId, aggregate.getOrderNo(), memberId, aggregate.getPayAmount());
        return new OrderResult(orderId, aggregate.getOrderNo(), aggregate.getPayAmount(),
                aggregate.getExpireAt());
    }

    /** 支付(模拟): 确认流水 → 原子核销券 → 状态机 → 履约(开VIP/赠积分/销量)。 */
    @Transactional
    public OrderAggregate pay(String memberId, String orderId, String payType) {
        OrderAggregate aggregate = ownedOrder(memberId, orderId);
        if (aggregate.isPayExpired()) {
            lazyCancel(aggregate, "支付超时自动取消");
            throw new BizException(ShopErrorCode.ORDER_EXPIRED);
        }
        String tradeNo = paymentPort.confirm(aggregate.getOrderNo(),
                payType == null || payType.isBlank() ? "mock" : payType);
        if (aggregate.getMemberCouponId() != null
                && !memberCouponService.markUsed(aggregate.getMemberCouponId(), aggregate.getId())) {
            throw new BizException(ShopErrorCode.MEMBER_COUPON_NOT_USABLE);
        }
        aggregate.markPaid(payType == null || payType.isBlank() ? "mock" : payType, tradeNo);
        orderRepository.update(aggregate);
        fulfill(aggregate);
        return aggregate;
    }

    /** 用户取消(仅待支付): 退券。 */
    @Transactional
    public void cancel(String memberId, String orderId) {
        OrderAggregate aggregate = ownedOrder(memberId, orderId);
        if (aggregate.getStatus() != OrderAggregate.STATUS_PENDING) {
            throw new BizException(ShopErrorCode.ORDER_STATUS_INVALID);
        }
        aggregate.cancel("用户主动取消");
        orderRepository.update(aggregate);
        if (aggregate.getMemberCouponId() != null) {
            memberCouponService.release(aggregate.getMemberCouponId());
        }
    }

    /** 后台发货(实物预留): 已支付→已完成。 */
    @Transactional
    public void adminShip(String orderId) {
        OrderAggregate aggregate = orderRepository.findById(orderId);
        if (aggregate == null) {
            throw new BizException(ShopErrorCode.ORDER_NOT_FOUND);
        }
        aggregate.ship();
        orderRepository.update(aggregate);
    }

    /** 后台关闭: 待支付/已支付→已取消, 退券(mock 无退款)。 */
    @Transactional
    public void adminClose(String orderId, String reason) {
        OrderAggregate aggregate = orderRepository.findById(orderId);
        if (aggregate == null) {
            throw new BizException(ShopErrorCode.ORDER_NOT_FOUND);
        }
        aggregate.cancel(reason == null || reason.isBlank() ? "后台关闭" : reason);
        orderRepository.update(aggregate);
        if (aggregate.getMemberCouponId() != null) {
            memberCouponService.release(aggregate.getMemberCouponId());
        }
    }

    /** 惰性超时取消(查询侧复用, 已取消/已支付不处理)。 */
    @Transactional
    public void lazyCancel(OrderAggregate aggregate, String reason) {
        aggregate.cancel(reason);
        orderRepository.update(aggregate);
        if (aggregate.getMemberCouponId() != null) {
            memberCouponService.release(aggregate.getMemberCouponId());
        }
    }

    /** 支付成功履约: 开/续 VIP、赠积分、权益商品发补签卡、销量累加(均幂等于本订单号)。 */
    private void fulfill(OrderAggregate aggregate) {
        int vipDays = aggregate.totalVipDays();
        if (vipDays > 0) {
            memberVipPort.grantVip(aggregate.getMemberId(), vipDays, "订单 " + aggregate.getOrderNo());
        }
        if (aggregate.getPointsGift() != null && aggregate.getPointsGift() > 0) {
            memberVipPort.giftPoints(aggregate.getMemberId(), aggregate.getPointsGift(),
                    aggregate.getOrderNo(), "购物赠送");
        }
        // 权益商品履约: benefit_key=makeup_card 的条目按件发放补签卡
        Map<String, Product> productMap = productRepository
                .findByIds(aggregate.getItems().stream().map(OrderItem::getProductId).distinct().toList()).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        for (OrderItem item : aggregate.getItems()) {
            Product product = productMap.get(item.getProductId());
            if (product != null && "makeup_card".equals(product.getBenefitKey())) {
                memberVipPort.grantMakeupCards(aggregate.getMemberId(), item.getQuantity(),
                        "订单 " + aggregate.getOrderNo());
            }
            productRepository.increaseSales(item.getProductId(), item.getQuantity());
        }
        log.info("[shop] order fulfilled no={} vipDays={} points={}",
                aggregate.getOrderNo(), vipDays, aggregate.getPointsGift());
    }

    private OrderAggregate ownedOrder(String memberId, String orderId) {
        OrderAggregate aggregate = orderRepository.findById(orderId);
        if (aggregate == null) {
            throw new BizException(ShopErrorCode.ORDER_NOT_FOUND);
        }
        if (!aggregate.getMemberId().equals(memberId)) {
            throw new BizException(ShopErrorCode.ORDER_NOT_OWNED);
        }
        return aggregate;
    }

    /** 下单明细命令(productId + quantity)。 */
    public record OrderItemCommand(String productId, Integer quantity) {
    }

    /** 下单结果(前端据此拉起支付)。 */
    public record OrderResult(String orderId, String orderNo, BigDecimal payAmount, LocalDateTime expireAt) {
    }
}
