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
package vip.mate.shop.order.trigger.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vip.mate.base.result.Result;
import vip.mate.shop.common.MemberIdentity;
import vip.mate.shop.order.application.command.OrderService;
import vip.mate.shop.order.application.query.OrderQueryService;

import java.math.BigDecimal;
import java.util.List;

/**
 * C 端订单入口(/api/v1/shop/orders) —— 下单/模拟支付/取消/我的订单(参考京东订单中心页)。
 *
 * @author mateaix
 */
@RestController
@RequestMapping("/api/v1/shop/orders")
@RequiredArgsConstructor
public class ShopOrderController {

    private final OrderService orderService;
    private final OrderQueryService orderQueryService;

    /** 下单: items 为空则取购物车勾选行, 返回订单号+应付金额。 */
    @PostMapping
    public Result<OrderService.OrderResult> create(@RequestBody CreateCommand command,
                                                   @RequestParam(required = false) String memberId) {
        return Result.ok(orderService.create(MemberIdentity.resolve(memberId),
                command.items(), command.memberCouponId(), command.remark()));
    }

    /** 我的订单, status: 0待支付/1已支付/2已完成/3已取消, 不传=全部。 */
    @GetMapping
    public Result<List<OrderQueryService.OrderView>> listMine(@RequestParam(required = false) Integer status,
                                                              @RequestParam(required = false) String memberId) {
        return Result.ok(orderQueryService.listMine(MemberIdentity.resolve(memberId), status));
    }

    /** 结算页券试算(基于整单金额与商品范围)。 */
    @GetMapping("/checkout-coupons")
    public Result<List<OrderQueryService.CheckoutCoupon>> checkoutCoupons(
            @RequestParam BigDecimal totalAmount,
            @RequestParam List<String> productIds,
            @RequestParam(required = false) String memberId) {
        return Result.ok(orderQueryService.checkoutCoupons(
                MemberIdentity.resolve(memberId), totalAmount, productIds));
    }

    @GetMapping("/{id}")
    public Result<OrderQueryService.OrderView> detail(@PathVariable String id,
                                                      @RequestParam(required = false) String memberId) {
        return Result.ok(orderQueryService.detail(MemberIdentity.resolve(memberId), id));
    }

    /** 模拟支付 + 履约(开VIP/核销券/赠积分)。 */
    @PostMapping("/{id}/pay")
    public Result<OrderQueryService.OrderView> pay(@PathVariable String id,
                                                   @RequestParam(required = false) String payType,
                                                   @RequestParam(required = false) String memberId) {
        return Result.ok(OrderQueryService.viewOf(
                orderService.pay(MemberIdentity.resolve(memberId), id, payType)));
    }

    @PostMapping("/{id}/cancel")
    public Result<Void> cancel(@PathVariable String id,
                               @RequestParam(required = false) String memberId) {
        orderService.cancel(MemberIdentity.resolve(memberId), id);
        return Result.ok();
    }

    /** 下单请求体。 */
    public record CreateCommand(List<OrderService.OrderItemCommand> items,
                                String memberCouponId,
                                String remark) {
    }
}
