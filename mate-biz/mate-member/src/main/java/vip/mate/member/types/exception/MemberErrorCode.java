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
package vip.mate.member.types.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import vip.mate.base.exception.ErrorCode;

/**
 * 会员业务错误码。
 *
 * <p>Code scheme per AGENTS.md: {MODULE}{TYPE}{SEQ} — module {@code MEM},
 * type {@code A} = param, {@code B} = business rule, {@code C} = external.
 *
 * @author mateaix
 */
@Getter
@AllArgsConstructor
public enum MemberErrorCode implements ErrorCode {

    // ---- 参数 ----
    MOBILE_INVALID("MEMA001", "手机号格式不正确"),
    PASSWORD_WEAK("MEMA002", "密码长度须为6-20位"),
    CAPTCHA_INVALID("MEMA003", "验证码错误或已过期"),
    EMAIL_INVALID("MEMA004", "邮箱格式不正确"),
    ACCOUNT_INVALID("MEMA005", "帐号名仅限字母/数字/下划线, 不能为纯数字"),

    // ---- 账号 ----
    MOBILE_REGISTERED("MEMB001", "该手机号已注册"),
    USERNAME_REGISTERED("MEMB002", "该用户名已被使用"),
    MEMBER_NOT_FOUND("MEMB003", "会员不存在"),
    LOGIN_FAILED("MEMB004", "手机号或密码错误"),
    MEMBER_FROZEN("MEMB005", "会员已冻结，请联系客服"),
    MEMBER_CANCELLED("MEMB006", "会员已注销"),
    PASSWORD_NOT_SET("MEMB007", "该账号未设置密码，请使用验证码登录"),

    // ---- 签到 ----
    ALREADY_SIGNED_TODAY("MEMB010", "今日已签到"),
    MAKEUP_DATE_INVALID("MEMB040", "仅可补签本月内、今天之前的漏签日"),
    ALREADY_SIGNED_DAY("MEMB041", "该日已有签到记录"),
    MAKEUP_CARD_INSUFFICIENT("MEMB042", "补签卡不足, 可积分兑换或购买"),
    LEVEL_NOT_FOUND("MEMB020", "等级不存在"),
    LEVEL_NO_DUPLICATE("MEMB021", "等级序号已存在"),
    LEVEL_HAS_MEMBERS("MEMB022", "该等级下存在会员，不可删除"),

    // ---- 积分 ----
    POINTS_INSUFFICIENT("MEMB030", "会员积分不足"),
    CHANGE_POINTS_EMPTY("MEMB031", "变动值不能为0");

    private final String code;
    private final String message;
}
