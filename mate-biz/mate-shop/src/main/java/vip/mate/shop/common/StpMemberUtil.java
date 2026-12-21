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
package vip.mate.shop.common;

import cn.dev33.satoken.stp.StpLogic;
import vip.mate.base.exception.BizException;

/**
 * C 端会员会话读取（Sa-Token 多账号体系, loginType = member）。
 *
 * <p>与 mate-member 的 {@code vip.mate.member.common.StpMemberUtil} 共享同一
 * Redis 会话存储: 单体同 JVM 直接可用; 微服务模式 mate-shop 与 mate-member
 * 连同一 Redis, member token 一样可解析。本模块只读校验, 不颁发 token。
 *
 * @author mateaix
 */
public final class StpMemberUtil {

    /** 独立账号体系, loginType = member（与 mate-member 颁发端一致）。 */
    public static final StpLogic STP_LOGIC = new StpLogic("member");

    private StpMemberUtil() {
    }

    /** 当前会员 id, 未登录返回 null。 */
    public static String getLoginIdOrNull() {
        Object id = STP_LOGIC.getLoginIdDefaultNull();
        return id == null ? null : id.toString();
    }

    /** 当前会员 id, 未登录抛业务异常(前端引导登录)。 */
    public static String getLoginIdOrThrow() {
        String id = getLoginIdOrNull();
        if (id == null) {
            throw new BizException("SHPC003", "请先登录会员");
        }
        return id;
    }
}
