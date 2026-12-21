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
package vip.mate.shop.product.domain.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 商城商品实体(mate_shop_product)，type=1 为会员套餐。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Product {

    private String id;
    private String name;
    private String subtitle;
    /** 1=会员套餐 2=虚拟商品 3=实物商品(预留) */
    private Integer type;
    /** 业务品类(券 scope=2 按此匹配), 如 素材/课程/周边 */
    private String category;
    /** 权益发放键: makeup_card=补签卡(支付成功按件发放) */
    private String benefitKey;
    private BigDecimal price;
    /** 划线价 */
    private BigDecimal originalPrice;
    /** 会员天数(type=1) */
    private Integer durationDays;
    private Integer pointsGift;
    /** 角标文案, 如 超值特惠 */
    private String tag;
    /** 权益标签 JSON 字符串, 如 ["享文档+AI权益"] */
    private String benefits;
    /** 轮播图 JSON 数组字符串, 如 ["a.jpg","b.jpg"] */
    private String images;
    private String coverUrl;
    /** 主视频URL(可选) */
    private String videoUrl;
    private String detail;
    /** 1上架/2下架 */
    private Integer status;
    private Integer sort;
    private Integer sales;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    /** 是否会员套餐(支付成功后需开通 VIP)。 */
    public boolean isVipPackage() {
        return type != null && type == 1 && durationDays != null && durationDays > 0;
    }

    /** 是否可售。 */
    public boolean onSale() {
        return status != null && status == 1;
    }
}
