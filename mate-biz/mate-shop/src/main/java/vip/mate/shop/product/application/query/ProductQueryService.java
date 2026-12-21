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
package vip.mate.shop.product.application.query;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import vip.mate.base.result.PageResult;
import vip.mate.shop.product.domain.adapter.repository.IProductRepository;
import vip.mate.shop.product.domain.model.entity.Product;

import java.util.List;

/** 商品读查询(C 端上架列表/详情 + 后台分页)。显式 bean 名避免单体下与 mate-crm 同名冲突。 */
@Service("shopProductQueryService")
@RequiredArgsConstructor
public class ProductQueryService {

    private final IProductRepository productRepository;

    /** C 端: 上架商品列表, type/category 可选(1=会员套餐)。 */
    public List<Product> listOnSale(Integer type, String category) {
        return productRepository.listOnSale(type, category);
    }

    /** 已使用品类去重列表(后台下拉/券品类范围候选)。 */
    public List<String> listCategories() {
        return productRepository.listCategories();
    }

    /** C 端: 仅返回上架详情。 */
    public Product findOnSale(String id) {
        Product product = productRepository.findById(id);
        return product != null && product.onSale() ? product : null;
    }

    public Product findById(String id) {
        return productRepository.findById(id);
    }

    public PageResult<Product> page(String keyword, Integer type, Integer status, String category, int pageNum, int pageSize) {
        return productRepository.page(keyword, type, status, category, pageNum, pageSize);
    }
}
