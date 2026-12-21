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
package vip.mate.member.level.infrastructure.dao.po;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 积分流水持久化对象(mate_member_points_log), 仅追加。 */
@Data
@TableName("mate_member_points_log")
public class PointsLogPO {

    /** change_type: 1签到/2购物/3后台调整/4过期/5注册赠送 */
    public static final int TYPE_SIGN_IN = 1;
    public static final int TYPE_PURCHASE = 2;
    public static final int TYPE_ADMIN = 3;
    public static final int TYPE_EXPIRE = 4;
    public static final int TYPE_REGISTER_GIFT = 5;
    /** 积分兑换(如补签卡) */
    public static final int TYPE_EXCHANGE = 6;

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    private String memberId;
    private String memberName;
    private Integer changeType;
    private Integer changePoints;
    private Integer balanceAfter;
    private String sourceId;
    private String remark;
    private String operatorId;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    @TableField(fill = FieldFill.INSERT)
    private Integer deleted;
}
