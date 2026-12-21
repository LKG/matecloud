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
package vip.mate.shop.product.trigger.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vip.mate.base.result.Result;
import vip.mate.shop.product.application.query.ProductQueryService;
import vip.mate.shop.product.domain.model.entity.Product;
import vip.mate.shop.types.exception.ShopErrorCode;

import java.util.List;

/**
 * C 端商品入口(/api/v1/shop/products) —— 免登录浏览(开通会员弹窗/商城首页)。
 *
 * @author mateaix
 */
@RestController
@RequestMapping("/api/v1/shop/products")
@RequiredArgsConstructor
public class ShopProductController {

    private final ProductQueryService productQueryService;

    /** 上架列表, type/category 可选(1=会员套餐)。 */
    @GetMapping
    public Result<List<Product>> list(@RequestParam(required = false) Integer type,
                                      @RequestParam(required = false) String category) {
        return Result.ok(productQueryService.listOnSale(type, category));
    }

    @GetMapping("/{id}")
    public Result<Product> detail(@PathVariable String id) {
        Product product = productQueryService.findOnSale(id);
        return product == null ? Result.fail(ShopErrorCode.PRODUCT_NOT_FOUND) : Result.ok(product);
    }
}
