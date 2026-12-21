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

/** 会员优惠券实例持久化对象(mate_shop_member_coupon)。 */
@Data
@TableName("mate_shop_member_coupon")
public class MemberCouponPO {

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    private String tenantId;
    private String memberId;
    private String couponId;
    private String code;
    /** ---- 模板快照 ---- */
    private String name;
    private Integer couponType;
    private BigDecimal discount;
    private BigDecimal minAmount;
    private BigDecimal maxDiscount;
    private Integer scope;
    private String scopeValues;
    /** ---- 实例状态 ---- */
    /** 1=用户领取 2=注册赠送 3=后台发放 */
    private Integer source;
    /** 1=未使用 2=已使用 3=已过期 */
    private Integer status;
    private LocalDateTime expireAt;
    private String orderId;
    private LocalDateTime usedAt;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    @TableField(fill = FieldFill.INSERT)
    private Integer deleted;
}
