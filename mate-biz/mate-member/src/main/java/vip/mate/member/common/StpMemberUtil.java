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
package vip.mate.member.common;

import cn.dev33.satoken.stp.SaLoginModel;
import cn.dev33.satoken.stp.StpLogic;

/**
 * C 端会员独立会话工具 —— Sa-Token 多账号体系。
 *
 * <p>以 {@code loginType = "member"} 与 B 端 admin 的默认会话彻底隔离: 会员 token
 * 无法通过 {@code StpUtil} 校验, 反之亦然。仅在 register/login 成功后由
 * {@code MemberAuthService} 调用 {@link #login} 颁发会员 token。
 *
 * @author mateaix
 */
public final class StpMemberUtil {

    /** 独立账号体系, loginType = member。 */
    public static final StpLogic STP_LOGIC = new StpLogic("member");

    /** "一周免登录" token 有效期(秒)。 */
    private static final long REMEMBER_TIMEOUT = 7L * 24 * 60 * 60;

    private StpMemberUtil() {
    }

    public static void login(String memberId) {
        STP_LOGIC.login(memberId);
    }

    /** remember=true 时签发 7 天有效期 token。 */
    public static void login(String memberId, boolean remember) {
        if (remember) {
            STP_LOGIC.login(memberId, new SaLoginModel().setTimeout(REMEMBER_TIMEOUT));
        } else {
            STP_LOGIC.login(memberId);
        }
    }

    public static String tokenValue() {
        return STP_LOGIC.getTokenValue();
    }

    public static String tokenName() {
        return STP_LOGIC.getTokenName();
    }

    public static long tokenTimeout() {
        return STP_LOGIC.getTokenTimeout();
    }

    /** 当前会员 id, 未登录返回 null。 */
    public static String getLoginIdOrNull() {
        Object id = STP_LOGIC.getLoginIdDefaultNull();
        return id == null ? null : id.toString();
    }

    public static void logout() {
        STP_LOGIC.logout();
    }

    /**
     * 登录/注册成功后把会员可读档案写入 member session, 供后台"在线会员"列表直接展示
     * (对齐 admin session 存 username/realName 的做法)。仅在 login 之后调用,
     * 否则 STP_LOGIC.getSession() 会因无当前会话而报错。
     */
    public static void stampProfile(String nickname, String username, String mobile) {
        STP_LOGIC.getSession().set("nickname", nickname);
        STP_LOGIC.getSession().set("username", username);
        STP_LOGIC.getSession().set("mobile", mobile);
    }
}
