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

import vip.mate.shop.product.domain.model.entity.Product;
import vip.mate.shop.product.infrastructure.dao.po.ProductPO;

/** 商品 PO &lt;-&gt; 实体转换。 */
public final class ProductAssembler {

    private ProductAssembler() {
    }

    public static ProductPO toPO(Product p) {
        ProductPO po = new ProductPO();
        po.setId(p.getId());
        po.setName(p.getName());
        po.setSubtitle(p.getSubtitle());
        po.setType(p.getType());
        po.setCategory(p.getCategory());
        po.setBenefitKey(p.getBenefitKey());
        po.setPrice(p.getPrice());
        po.setOriginalPrice(p.getOriginalPrice());
        po.setDurationDays(p.getDurationDays());
        po.setPointsGift(p.getPointsGift());
        po.setTag(p.getTag());
        po.setBenefits(p.getBenefits());
        po.setImages(p.getImages());
        po.setCoverUrl(p.getCoverUrl());
        po.setVideoUrl(p.getVideoUrl());
        po.setDetail(p.getDetail());
        po.setStatus(p.getStatus());
        po.setSort(p.getSort());
        po.setSales(p.getSales());
        po.setRemark(p.getRemark());
        return po;
    }

    public static Product toEntity(ProductPO po) {
        return Product.builder()
                .id(po.getId())
                .name(po.getName())
                .subtitle(po.getSubtitle())
                .type(po.getType())
                .category(po.getCategory())
                .benefitKey(po.getBenefitKey())
                .price(po.getPrice())
                .originalPrice(po.getOriginalPrice())
                .durationDays(po.getDurationDays())
                .pointsGift(po.getPointsGift())
                .tag(po.getTag())
                .benefits(po.getBenefits())
                .images(po.getImages())
                .coverUrl(po.getCoverUrl())
                .videoUrl(po.getVideoUrl())
                .detail(po.getDetail())
                .status(po.getStatus())
                .sort(po.getSort())
                .sales(po.getSales())
                .remark(po.getRemark())
                .createdAt(po.getCreatedAt())
                .updatedAt(po.getUpdatedAt())
                .build();
    }
}
