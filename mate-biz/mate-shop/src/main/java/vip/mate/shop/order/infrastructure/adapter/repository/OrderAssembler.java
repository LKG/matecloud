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
package vip.mate.shop.order.infrastructure.adapter.repository;

import vip.mate.shop.order.domain.model.aggregate.OrderAggregate;
import vip.mate.shop.order.domain.model.entity.OrderItem;
import vip.mate.shop.order.infrastructure.dao.po.OrderItemPO;
import vip.mate.shop.order.infrastructure.dao.po.OrderPO;

import java.util.List;

/** 订单聚合 ↔ PO 手写转换。 */
public final class OrderAssembler {

    private OrderAssembler() {
    }

    public static OrderPO toPO(OrderAggregate agg) {
        OrderPO po = new OrderPO();
        po.setId(agg.getId());
        po.setOrderNo(agg.getOrderNo());
        po.setMemberId(agg.getMemberId());
        po.setMemberName(agg.getMemberName());
        po.setProductType(agg.getProductType());
        po.setTotalAmount(agg.getTotalAmount());
        po.setDiscountAmount(agg.getDiscountAmount());
        po.setPayAmount(agg.getPayAmount());
        po.setPayType(agg.getPayType());
        po.setTradeNo(agg.getTradeNo());
        po.setStatus(agg.getStatus());
        po.setMemberCouponId(agg.getMemberCouponId());
        po.setPointsGift(agg.getPointsGift());
        po.setPayAt(agg.getPayAt());
        po.setFinishAt(agg.getFinishAt());
        po.setCancelAt(agg.getCancelAt());
        po.setCancelReason(agg.getCancelReason());
        po.setExpireAt(agg.getExpireAt());
        po.setRemark(agg.getRemark());
        po.setCreatedAt(agg.getCreatedAt());
        return po;
    }

    public static OrderItemPO toItemPO(OrderItem item) {
        OrderItemPO po = new OrderItemPO();
        po.setId(item.getId());
        po.setOrderId(item.getOrderId());
        po.setProductId(item.getProductId());
        po.setProductName(item.getProductName());
        po.setProductType(item.getProductType());
        po.setDurationDays(item.getDurationDays());
        po.setCoverUrl(item.getCoverUrl());
        po.setPrice(item.getPrice());
        po.setQuantity(item.getQuantity());
        po.setSubtotal(item.getSubtotal());
        return po;
    }

    public static OrderItem toItem(OrderItemPO po) {
        return OrderItem.builder()
                .id(po.getId())
                .orderId(po.getOrderId())
                .productId(po.getProductId())
                .productName(po.getProductName())
                .productType(po.getProductType())
                .durationDays(po.getDurationDays())
                .coverUrl(po.getCoverUrl())
                .price(po.getPrice())
                .quantity(po.getQuantity())
                .subtotal(po.getSubtotal())
                .build();
    }

    public static OrderAggregate toAggregate(OrderPO po, List<OrderItemPO> itemPOs) {
        return OrderAggregate.builder()
                .id(po.getId())
                .orderNo(po.getOrderNo())
                .memberId(po.getMemberId())
                .memberName(po.getMemberName())
                .productType(po.getProductType())
                .totalAmount(po.getTotalAmount())
                .discountAmount(po.getDiscountAmount())
                .payAmount(po.getPayAmount())
                .payType(po.getPayType())
                .tradeNo(po.getTradeNo())
                .status(po.getStatus())
                .memberCouponId(po.getMemberCouponId())
                .pointsGift(po.getPointsGift())
                .payAt(po.getPayAt())
                .finishAt(po.getFinishAt())
                .cancelAt(po.getCancelAt())
                .cancelReason(po.getCancelReason())
                .expireAt(po.getExpireAt())
                .remark(po.getRemark())
                .createdAt(po.getCreatedAt())
                .items(itemPOs.stream().map(OrderAssembler::toItem).toList())
                .build();
    }
}
