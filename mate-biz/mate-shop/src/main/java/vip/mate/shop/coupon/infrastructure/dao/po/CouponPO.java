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
package vip.mate.shop.coupon.infrastructure.dao.po;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** 优惠券模板持久化对象(mate_shop_coupon)。 */
@Data
@TableName("mate_shop_coupon")
public class CouponPO {

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    private String tenantId;
    private String name;
    private String tag;
    private String descText;
    /** 1=满减 2=折扣 */
    private Integer couponType;
    /** 满减=金额; 折扣=折扣率(8.5=85折) */
    private BigDecimal discount;
    private BigDecimal minAmount;
    /** 折扣券抵扣上限, 空=不限 */
    private BigDecimal maxDiscount;
    /** 0=不限量 */
    private Integer totalCount;
    private Integer receivedCount;
    /** 0=不限 */
    private Integer perLimit;
    /** 0=通用可领 1=注册赠 3=仅后台发放 */
    private Integer receiveType;
    /** 0=新老同享 1=仅新用户 2=仅老用户(口径: 有无已支付订单) */
    private Integer userScope;
    /** 1=领取后相对天数 2=固定起止 */
    private Integer timeType;
    private Integer days;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    /** 0=全场 1=指定商品 2=指定品类 */
    private Integer scope;
    /** JSON 数组字符串(scope=1 商品ID / scope=2 品类) */
    private String scopeValues;
    /** 1=启用 2=停用 */
    private Integer status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    @TableField(fill = FieldFill.INSERT)
    private Integer deleted;
}
