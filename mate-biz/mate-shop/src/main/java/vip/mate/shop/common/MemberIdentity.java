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

import cn.dev33.satoken.stp.StpUtil;
import vip.mate.base.exception.BizException;

/**
 * C 端会员 id 解析(与 mate-member MemberController 同款策略):
 * member realm 会话优先, 单体联调允许 admin 会话携带 memberId 冒烟。
 */
public final class MemberIdentity {

    private MemberIdentity() {
    }

    public static String resolve(String memberIdParam) {
        String fromMember = StpMemberUtil.getLoginIdOrNull();
        if (fromMember != null) {
            return fromMember;
        }
        if (StpUtil.isLogin() && memberIdParam != null && !memberIdParam.isBlank()) {
            return memberIdParam;
        }
        throw new BizException("SHPC003", "请先登录会员");
    }
}
