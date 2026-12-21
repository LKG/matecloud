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
package vip.mate.shop.cart.trigger.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vip.mate.base.result.Result;
import vip.mate.shop.cart.application.command.CartService;
import vip.mate.shop.common.MemberIdentity;

import java.util.List;

/**
 * C 端购物车入口(/api/v1/shop/cart) —— 需会员登录(member realm 或 admin+memberId)。
 *
 * @author mateaix
 */
@RestController
@RequestMapping("/api/v1/shop/cart")
@RequiredArgsConstructor
public class ShopCartController {

    private final CartService cartService;

    @GetMapping
    public Result<List<CartService.CartView>> list(@RequestParam(required = false) String memberId) {
        return Result.ok(cartService.list(MemberIdentity.resolve(memberId)));
    }

    /** 加购(已存在则合并数量)。 */
    @PostMapping
    public Result<Void> add(@RequestBody AddCommand command,
                            @RequestParam(required = false) String memberId) {
        cartService.add(MemberIdentity.resolve(memberId), command.productId(),
                command.quantity() == null ? 1 : command.quantity());
        return Result.ok();
    }

    /** 改数量/勾选(quantity、selected 均可选)。 */
    @PutMapping("/{cartId}")
    public Result<Void> update(@PathVariable String cartId,
                               @RequestBody UpdateCommand command,
                               @RequestParam(required = false) String memberId) {
        cartService.update(MemberIdentity.resolve(memberId), cartId, command.quantity(), command.selected());
        return Result.ok();
    }

    @DeleteMapping("/{cartId}")
    public Result<Void> remove(@PathVariable String cartId,
                               @RequestParam(required = false) String memberId) {
        cartService.remove(MemberIdentity.resolve(memberId), cartId);
        return Result.ok();
    }

    /** 加购请求体。 */
    public record AddCommand(String productId, Integer quantity) {
    }

    /** 更新请求体。 */
    public record UpdateCommand(Integer quantity, Integer selected) {
    }
}
