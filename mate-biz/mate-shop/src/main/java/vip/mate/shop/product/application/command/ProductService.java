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
package vip.mate.shop.product.application.command;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vip.mate.base.exception.BizException;
import vip.mate.shop.product.domain.adapter.repository.IProductRepository;
import vip.mate.shop.product.domain.model.entity.Product;
import vip.mate.shop.types.exception.ShopErrorCode;

import java.math.BigDecimal;

/** 商品后台写操作(CRUD/上下架)。 */
@Service
@RequiredArgsConstructor
public class ProductService {

    private final IProductRepository productRepository;

    @Transactional
    public String create(ProductCommand cmd) {
        validate(cmd);
        if (productRepository.existsByName(cmd.name(), null)) {
            throw new BizException(ShopErrorCode.PRODUCT_NAME_DUPLICATE);
        }
        productRepository.save(toEntity(cmd, null));
        return cmd.name();
    }

    @Transactional
    public void update(String id, ProductCommand cmd) {
        validate(cmd);
        Product exist = productRepository.findById(id);
        if (exist == null) {
            throw new BizException(ShopErrorCode.PRODUCT_NOT_FOUND);
        }
        if (productRepository.existsByName(cmd.name(), id)) {
            throw new BizException(ShopErrorCode.PRODUCT_NAME_DUPLICATE);
        }
        productRepository.update(toEntity(cmd, id));
    }

    @Transactional
    public void delete(String id) {
        productRepository.deleteById(id);
    }

    /** 上下架: status 1/2。 */
    @Transactional
    public void changeStatus(String id, int status) {
        Product exist = productRepository.findById(id);
        if (exist == null) {
            throw new BizException(ShopErrorCode.PRODUCT_NOT_FOUND);
        }
        exist.setStatus(status);
        productRepository.update(exist);
    }

    private static void validate(ProductCommand cmd) {
        if (cmd.name() == null || cmd.name().isBlank()) {
            throw new BizException(ShopErrorCode.PRODUCT_ID_EMPTY.getCode(), "商品名称不能为空");
        }
        if (cmd.price() == null || cmd.price().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException(ShopErrorCode.PRODUCT_ID_EMPTY.getCode(), "售价须大于0");
        }
    }

    private static Product toEntity(ProductCommand cmd, String id) {
        return Product.builder()
                .id(id)
                .name(cmd.name())
                .subtitle(cmd.subtitle())
                .type(cmd.type() == null ? 2 : cmd.type())
                .category(cmd.category())
                .benefitKey(cmd.benefitKey())
                .price(cmd.price())
                .originalPrice(cmd.originalPrice())
                .durationDays(cmd.durationDays() == null ? 0 : cmd.durationDays())
                .pointsGift(cmd.pointsGift() == null ? 0 : cmd.pointsGift())
                .tag(cmd.tag())
                .benefits(cmd.benefits())
                .images(cmd.images())
                .coverUrl(resolveCover(cmd.coverUrl(), cmd.images()))
                .videoUrl(cmd.videoUrl())
                .detail(cmd.detail())
                .status(cmd.status() == null ? 1 : cmd.status())
                .sort(cmd.sort() == null ? 0 : cmd.sort())
                .remark(cmd.remark())
                .build();
    }

    /** 封面缺省兼容: 未显式传 coverUrl 时取轮播图首图。 */
    private static String resolveCover(String coverUrl, String images) {
        if (coverUrl != null && !coverUrl.isBlank()) {
            return coverUrl;
        }
        if (images == null) {
            return null;
        }
        int a = images.indexOf('"');
        if (a < 0) {
            return null;
        }
        int b = images.indexOf('"', a + 1);
        return b > a ? images.substring(a + 1, b) : null;
    }

    /** 商品新增/编辑命令(benefits/images 为 JSON 数组字符串)。 */
    public record ProductCommand(
            String name,
            String subtitle,
            Integer type,
            String category,
            String benefitKey,
            BigDecimal price,
            BigDecimal originalPrice,
            Integer durationDays,
            Integer pointsGift,
            String tag,
            String benefits,
            String images,
            String coverUrl,
            String videoUrl,
            String detail,
            Integer status,
            Integer sort,
            String remark) {
    }
}
