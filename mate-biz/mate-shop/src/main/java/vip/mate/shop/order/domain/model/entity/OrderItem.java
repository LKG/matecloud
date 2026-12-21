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
package vip.mate.shop.order.domain.model.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 订单明细实体(mate_shop_order_item), 仅追加 + 商品快照。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrderItem {

    private String id;
    private String orderId;
    private String productId;
    /** 下单时商品名快照 */
    private String productName;
    /** 1=会员套餐 2=虚拟 3=实物 */
    private Integer productType;
    /** 会员天数快照 */
    private Integer durationDays;
    private String coverUrl;
    private BigDecimal price;
    private Integer quantity;
    private BigDecimal subtotal;

    /** 该明细应开通的会员天数(type=1 时 = durationDays * quantity)。 */
    public int vipDays() {
        return productType != null && productType == 1 && durationDays != null
                ? durationDays * (quantity == null ? 1 : quantity)
                : 0;
    }
}
