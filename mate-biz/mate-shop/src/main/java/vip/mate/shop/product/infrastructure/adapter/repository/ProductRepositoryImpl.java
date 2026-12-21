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
package vip.mate.shop.product.infrastructure.adapter.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import vip.mate.base.result.PageResult;
import vip.mate.shop.product.domain.adapter.repository.IProductRepository;
import vip.mate.shop.product.domain.model.entity.Product;
import vip.mate.shop.product.infrastructure.dao.ProductDao;
import vip.mate.shop.product.infrastructure.dao.po.ProductPO;

import java.util.List;

/** 商品仓储实现: PO&lt;-&gt;实体转换 + wrapper 条件分页。显式 bean 名避免单体下与 mate-crm 同名冲突。 */
@Repository("shopProductRepositoryImpl")
@RequiredArgsConstructor
public class ProductRepositoryImpl implements IProductRepository {

    private final ProductDao productDao;

    @Override
    public void save(Product product) {
        ProductPO po = ProductAssembler.toPO(product);
        productDao.insert(po);
        product.setId(po.getId());
    }

    @Override
    public void update(Product product) {
        productDao.updateById(ProductAssembler.toPO(product));
    }

    @Override
    public void deleteById(String id) {
        productDao.deleteById(id);
    }

    @Override
    public Product findById(String id) {
        ProductPO po = productDao.selectById(id);
        return po == null ? null : ProductAssembler.toEntity(po);
    }

    @Override
    public List<Product> findByIds(List<String> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return productDao.selectBatchIds(ids).stream().map(ProductAssembler::toEntity).toList();
    }

    @Override
    public List<Product> listOnSale(Integer type, String category) {
        return productDao.selectList(new LambdaQueryWrapper<ProductPO>()
                        .eq(ProductPO::getStatus, 1)
                        .eq(type != null, ProductPO::getType, type)
                        .eq(category != null && !category.isBlank(), ProductPO::getCategory, category)
                        .orderByAsc(ProductPO::getSort)
                        .orderByDesc(ProductPO::getCreatedAt))
                .stream().map(ProductAssembler::toEntity).toList();
    }

    @Override
    public List<String> listCategories() {
        return productDao.selectList(new LambdaQueryWrapper<ProductPO>()
                        .select(ProductPO::getCategory)
                        .isNotNull(ProductPO::getCategory)
                        .groupBy(ProductPO::getCategory))
                .stream().map(ProductPO::getCategory).filter(c -> c != null && !c.isBlank()).toList();
    }

    @Override
    public boolean existsByName(String name, String excludeId) {
        return productDao.selectCount(new LambdaQueryWrapper<ProductPO>()
                .eq(ProductPO::getName, name)
                .ne(excludeId != null, ProductPO::getId, excludeId)) > 0;
    }

    @Override
    public PageResult<Product> page(String keyword, Integer type, Integer status, String category, int pageNum, int pageSize) {
        LambdaQueryWrapper<ProductPO> wrapper = new LambdaQueryWrapper<>();
        wrapper.like(keyword != null && !keyword.isBlank(), ProductPO::getName, keyword)
                .eq(type != null, ProductPO::getType, type)
                .eq(status != null, ProductPO::getStatus, status)
                .eq(category != null && !category.isBlank(), ProductPO::getCategory, category)
                .orderByAsc(ProductPO::getSort)
                .orderByDesc(ProductPO::getCreatedAt);
        Page<ProductPO> result = productDao.selectPage(new Page<>(pageNum, pageSize), wrapper);
        List<Product> list = result.getRecords().stream().map(ProductAssembler::toEntity).toList();
        return PageResult.of(list, result.getTotal());
    }

    @Override
    public void increaseSales(String productId, int quantity) {
        productDao.increaseSales(productId, quantity);
    }
}
