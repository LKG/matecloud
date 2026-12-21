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
package vip.mate.shop.types.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import vip.mate.base.exception.ErrorCode;

/**
 * 商城业务错误码。
 *
 * <p>Code scheme per AGENTS.md: {MODULE}{TYPE}{SEQ} — module {@code SHP},
 * type {@code A} = param, {@code B} = business rule, {@code C} = external/RPC.
 *
 * @author mateaix
 */
@Getter
@AllArgsConstructor
public enum ShopErrorCode implements ErrorCode {

    // ---- 参数 ----
    PRODUCT_ID_EMPTY("SHPA001", "商品ID不能为空"),
    CART_EMPTY("SHPA002", "请先勾选要结算的商品"),
    ORDER_ITEMS_EMPTY("SHPA003", "订单商品不能为空"),
    COUPON_ID_EMPTY("SHPA004", "优惠券ID不能为空"),
    QUANTITY_INVALID("SHPA005", "数量须为1-999"),

    // ---- 商品 ----
    PRODUCT_NOT_FOUND("SHPB001", "商品不存在"),
    PRODUCT_OFF_SHELF("SHPB002", "商品已下架"),
    PRODUCT_NAME_DUPLICATE("SHPB003", "商品名称已存在"),

    // ---- 优惠券 ----
    COUPON_NOT_FOUND("SHPB010", "优惠券不存在"),
    COUPON_OFFLINE("SHPB011", "优惠券已下架"),
    COUPON_SOLD_OUT("SHPB012", "优惠券已领完"),
    COUPON_LIMIT_REACHED("SHPB013", "已达该券每人限领数量"),
    COUPON_ALREADY_RECEIVED("SHPB014", "已领取过该优惠券"),
    MEMBER_COUPON_NOT_FOUND("SHPB015", "优惠券不存在或不属于当前会员"),
    MEMBER_COUPON_NOT_USABLE("SHPB016", "优惠券已使用或已过期"),
    MEMBER_COUPON_BELOW_MIN("SHPB017", "订单金额未达到优惠券使用门槛"),
    COUPON_USER_SCOPE_ONLY("SHPB018", "该券仅限指定用户群体领取"),

    // ---- 订单 ----
    ORDER_NOT_FOUND("SHPB020", "订单不存在"),
    ORDER_NOT_OWNED("SHPB021", "订单不属于当前会员"),
    ORDER_STATUS_INVALID("SHPB022", "当前订单状态不允许该操作"),
    ORDER_EXPIRED("SHPB023", "订单已超时取消，请重新下单"),

    // ---- 外部(RPC/支付) ----
    MEMBER_RPC_FAILED("SHPC001", "会员服务调用失败，请稍后重试"),
    PAY_FAILED("SHPC002", "支付确认失败，请稍后重试");

    private final String code;
    private final String message;
}
