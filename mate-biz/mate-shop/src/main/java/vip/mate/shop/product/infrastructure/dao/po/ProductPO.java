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
package vip.mate.shop.product.infrastructure.dao.po;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 商品持久化对象(mate_shop_product)。 */
@Data
@TableName("mate_shop_product")
public class ProductPO {

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    /** 租户列, 依赖 DB 默认值 '1' */
    private String tenantId;

    private String name;
    private String subtitle;
    /** 1=会员套餐 2=虚拟商品 3=实物商品 */
    private Integer type;
    /** 业务品类(券 scope=2 按此匹配) */
    private String category;
    /** 权益发放键: makeup_card=补签卡 */
    private String benefitKey;
    private BigDecimal price;
    private BigDecimal originalPrice;
    private Integer durationDays;
    private Integer pointsGift;
    private String tag;
    /** JSON 数组字符串 */
    private String benefits;
    /** 轮播图 JSON 数组字符串 */
    private String images;
    private String coverUrl;
    /** 主视频URL */
    private String videoUrl;
    private String detail;
    private Integer status;
    private Integer sort;
    private Integer sales;
    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    @TableField(fill = FieldFill.INSERT)
    private Integer deleted;
}
