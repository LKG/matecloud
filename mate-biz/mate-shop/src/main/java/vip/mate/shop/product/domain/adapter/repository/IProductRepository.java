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
package vip.mate.shop.product.domain.adapter.repository;

import vip.mate.base.result.PageResult;
import vip.mate.shop.product.domain.model.entity.Product;

import java.util.List;

/** 商品仓储端口。 */
public interface IProductRepository {

    void save(Product product);

    void update(Product product);

    void deleteById(String id);

    Product findById(String id);

    List<Product> findByIds(List<String> ids);

    List<Product> listOnSale(Integer type, String category);

    /** 已使用品类去重列表(后台品类下拉/券 scope=2 候选)。 */
    List<String> listCategories();

    boolean existsByName(String name, String excludeId);

    PageResult<Product> page(String keyword, Integer type, Integer status, String category, int pageNum, int pageSize);

    /** 支付成功后销量累加(按明细行)。 */
    void increaseSales(String productId, int quantity);
}
