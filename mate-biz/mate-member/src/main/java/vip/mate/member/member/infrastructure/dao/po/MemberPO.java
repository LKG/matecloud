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
package vip.mate.member.member.infrastructure.dao.po;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 会员持久化对象(mate_member)。 */
@Data
@TableName("mate_member")
public class MemberPO {

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    private String memberNo;

    /** 租户列, 依赖 DB 默认值 '1' */
    private String tenantId;

    private String username;
    private String mobile;
    private String password;
    /** 邮箱(登录辅助键, 可空) */
    private String email;
    /** 密码算法: BCRYPT/MD5(历史导入) */
    private String pwdAlgo;
    /** 历史 MD5 盐值(salt_key), 升级 BCrypt 后清空 */
    private String pwdSalt;
    /** 1=要求下次登录强制改密(沉睡导入账号加固) */
    private Integer requirePwdChange;
    private String nickname;
    private String avatar;
    private Integer gender;
    private LocalDate birthday;
    private Integer status;
    private String levelId;
    private String levelName;
    private Integer points;
    private Integer growth;
    private String registerSource;
    /** 推荐人 */
    private String referee;
    /** QQ 号 */
    private String qq;
    /** 注册渠道(原样保留) */
    private String channel;
    /** 真实姓名 */
    private String realName;
    /** 身份证号 */
    private String idCard;
    /** 是否 VIP(历史标记) */
    private Integer isVip;
    /** VIP 到期时间(商城订单支付后续期) */
    private LocalDateTime vipExpireAt;
    private LocalDateTime lastLoginAt;
    private LocalDate lastSignInDate;
    private Integer continuousSignDays;
    private Integer totalSignDays;
    /** 补签卡持有数 */
    private Integer makeupCards;
    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;

    @TableLogic
    @TableField(fill = FieldFill.INSERT)
    private Integer deleted;
}
