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
package vip.mate.shop.trigger.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.annotation.SaCheckPermission;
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
import vip.mate.base.result.PageResult;
import vip.mate.base.result.Result;
import vip.mate.shop.coupon.application.command.CouponService;
import vip.mate.shop.coupon.infrastructure.dao.po.CouponPO;
import vip.mate.shop.order.application.command.OrderService;
import vip.mate.shop.order.application.query.OrderQueryService;
import vip.mate.shop.product.application.command.ProductService;
import vip.mate.shop.product.application.query.ProductQueryService;
import vip.mate.shop.product.domain.model.entity.Product;

import java.util.List;

/**
 * 商城后台管理入口(/api/v1/shop/admin)。
 *
 * <p>类级 {@code @SaCheckLogin} + 方法级 {@code @SaCheckPermission}, 权限键对齐
 * menu-manifest.yml 的 {@code shop:*}; 本路径不在 MonolithSecurityConfig 放行清单,
 * 始终走 admin 会话鉴权。
 *
 * @author mateaix
 */
@RestController
@RequestMapping("/api/v1/shop/admin")
@RequiredArgsConstructor
@SaCheckLogin
public class ShopAdminController {

    private final ProductService productService;
    private final ProductQueryService productQueryService;
    private final CouponService couponService;
    private final OrderService orderService;
    private final OrderQueryService orderQueryService;

    // ---- 商品 ----

    @GetMapping("/products")
    @SaCheckPermission("shop:product:list")
    public Result<PageResult<Product>> pageProducts(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer type,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return Result.ok(productQueryService.page(keyword, type, status, category, pageNum, pageSize));
    }

    /** 已使用品类去重列表(商品表单候选/券 scope=2 选择器)。 */
    @GetMapping("/products/categories")
    @SaCheckPermission("shop:product:list")
    public Result<List<String>> listCategories() {
        return Result.ok(productQueryService.listCategories());
    }

    @PostMapping("/products")
    @SaCheckPermission("shop:product:add")
    public Result<String> createProduct(@RequestBody ProductService.ProductCommand command) {
        return Result.ok(productService.create(command));
    }

    @PutMapping("/products/{id}")
    @SaCheckPermission("shop:product:edit")
    public Result<Void> updateProduct(@PathVariable String id,
                                      @RequestBody ProductService.ProductCommand command) {
        productService.update(id, command);
        return Result.ok();
    }

    /** 上下架: status 1/2。 */
    @PutMapping("/products/{id}/status")
    @SaCheckPermission("shop:product:edit")
    public Result<Void> changeProductStatus(@PathVariable String id, @RequestParam int status) {
        productService.changeStatus(id, status);
        return Result.ok();
    }

    @DeleteMapping("/products/{id}")
    @SaCheckPermission("shop:product:delete")
    public Result<Void> deleteProduct(@PathVariable String id) {
        productService.delete(id);
        return Result.ok();
    }

    // ---- 优惠券 ----

    @GetMapping("/coupons")
    @SaCheckPermission("shop:coupon:list")
    public Result<List<CouponPO>> listCoupons(@RequestParam(required = false) String keyword) {
        return Result.ok(couponService.list(keyword));
    }

    @PostMapping("/coupons")
    @SaCheckPermission("shop:coupon:add")
    public Result<String> createCoupon(@RequestBody CouponService.CouponCommand command) {
        return Result.ok(couponService.create(command));
    }

    @PutMapping("/coupons/{id}")
    @SaCheckPermission("shop:coupon:edit")
    public Result<Void> updateCoupon(@PathVariable String id,
                                     @RequestBody CouponService.CouponCommand command) {
        couponService.update(id, command);
        return Result.ok();
    }

    /** 启停: status 1/2。 */
    @PutMapping("/coupons/{id}/status")
    @SaCheckPermission("shop:coupon:edit")
    public Result<Void> changeCouponStatus(@PathVariable String id, @RequestParam int status) {
        couponService.changeStatus(id, status);
        return Result.ok();
    }

    @DeleteMapping("/coupons/{id}")
    @SaCheckPermission("shop:coupon:delete")
    public Result<Void> deleteCoupon(@PathVariable String id) {
        couponService.delete(id);
        return Result.ok();
    }

    /** 定向发券, 返回实发张数。 */
    @PostMapping("/coupons/{id}/grant")
    @SaCheckPermission("shop:coupon:grant")
    public Result<Integer> grantCoupon(@PathVariable String id, @RequestBody GrantCommand command) {
        return Result.ok(couponService.grant(id, command.memberIds()));
    }

    // ---- 订单 ----

    @GetMapping("/orders")
    @SaCheckPermission("shop:order:list")
    public Result<List<OrderQueryService.OrderView>> listOrders(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status) {
        return Result.ok(orderQueryService.listForAdmin(keyword, status));
    }

    @GetMapping("/orders/{id}")
    @SaCheckPermission("shop:order:detail")
    public Result<OrderQueryService.OrderView> orderDetail(@PathVariable String id) {
        return Result.ok(orderQueryService.detailForAdmin(id));
    }

    /** 发货(实物预留): 已支付→已完成。 */
    @PostMapping("/orders/{id}/ship")
    @SaCheckPermission("shop:order:ship")
    public Result<Void> shipOrder(@PathVariable String id) {
        orderService.adminShip(id);
        return Result.ok();
    }

    /** 关闭订单: 退券(mock 无退款)。 */
    @PostMapping("/orders/{id}/close")
    @SaCheckPermission("shop:order:close")
    public Result<Void> closeOrder(@PathVariable String id,
                                   @RequestParam(required = false) String reason) {
        orderService.adminClose(id, reason);
        return Result.ok();
    }

    /** 定向发券请求体。 */
    public record GrantCommand(List<String> memberIds) {
    }
}
