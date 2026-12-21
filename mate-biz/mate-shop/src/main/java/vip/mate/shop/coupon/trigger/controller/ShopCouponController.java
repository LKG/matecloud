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
package vip.mate.shop.coupon.trigger.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vip.mate.base.result.Result;
import vip.mate.shop.common.MemberIdentity;
import vip.mate.shop.coupon.application.command.MemberCouponService;
import vip.mate.shop.coupon.infrastructure.dao.po.MemberCouponPO;

import java.util.List;

/**
 * C 端优惠券入口(/api/v1/shop/coupons) —— 领券中心/领取/我的券包(参考京东券列表页)。
 *
 * @author mateaix
 */
@RestController
@RequestMapping("/api/v1/shop/coupons")
@RequiredArgsConstructor
public class ShopCouponController {

    private final MemberCouponService memberCouponService;

    /** 领券中心(可领模板 + 我已领数)。 */
    @GetMapping("/center")
    public Result<List<MemberCouponService.CenterView>> center(@RequestParam(required = false) String memberId) {
        return Result.ok(memberCouponService.center(MemberIdentity.resolve(memberId)));
    }

    /** 领取, 返回券实例ID。 */
    @PostMapping("/{couponId}/receive")
    public Result<String> receive(@PathVariable String couponId,
                                  @RequestParam(required = false) String memberId) {
        return Result.ok(memberCouponService.receive(MemberIdentity.resolve(memberId), couponId));
    }

    /** 我的券包, status: 1未用/2已用/3过期, 不传=全部。 */
    @GetMapping("/mine")
    public Result<List<MemberCouponPO>> mine(@RequestParam(required = false) Integer status,
                                             @RequestParam(required = false) String memberId) {
        return Result.ok(memberCouponService.mine(MemberIdentity.resolve(memberId), status));
    }
}
