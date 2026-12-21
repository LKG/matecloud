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
package vip.mate.member.member.domain.model.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** 会员实体(mate_member)。 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Member {

    private String id;
    private String memberNo;
    private String username;
    private String mobile;
    /** BCrypt 哈希, 永不出现在 JSON 响应中 */
    @JsonIgnore
    private String password;
    /** 邮箱(登录辅助键, 可空) */
    private String email;
    /** 密码算法: BCRYPT/MD5(历史导入) */
    @JsonIgnore
    private String pwdAlgo;
    /** 历史 MD5 盐值, 永不出现在 JSON */
    @JsonIgnore
    private String pwdSalt;
    /** 1=要求下次登录强制改密 */
    private Integer requirePwdChange;
    private String nickname;
    private String avatar;
    private Integer gender;
    private LocalDate birthday;
    /** 1正常/2冻结/3注销 */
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
    /** 注册渠道 */
    private String channel;
    /** 真实姓名 */
    private String realName;
    /** 身份证号 */
    private String idCard;
    /** 是否 VIP */
    private Integer isVip;
    /** VIP 到期时间(NULL=非VIP或历史长期VIP), 商城订单支付后续期 */
    private LocalDateTime vipExpireAt;
    private LocalDateTime lastLoginAt;
    private LocalDate lastSignInDate;
    private Integer continuousSignDays;
    private Integer totalSignDays;
    /** 补签卡持有数(商城购买/积分兑换增加, 补签消耗) */
    private Integer makeupCards;
    private String remark;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
