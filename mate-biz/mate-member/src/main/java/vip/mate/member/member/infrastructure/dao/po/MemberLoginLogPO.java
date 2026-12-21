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
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/** 会员登录日志持久化对象(mate_member_login_log), 仅追加。 */
@Data
@TableName("mate_member_login_log")
public class MemberLoginLogPO {

    public static final String TYPE_PASSWORD = "PASSWORD";
    public static final String TYPE_REGISTER = "REGISTER";
    public static final String TYPE_MOBILE = "MOBILE";

    @TableId(type = IdType.ASSIGN_ID)
    private String id;

    private String memberId;
    private String memberNo;
    private String mobile;
    private String nickname;
    private String loginType;

    @TableField("client_ip")
    private String clientIp;

    @TableField("user_agent")
    private String userAgent;

    /** 0 = 成功, 1 = 失败。 */
    private Integer status;

    @TableField("fail_msg")
    private String failMsg;

    @TableField(value = "created_at", fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
