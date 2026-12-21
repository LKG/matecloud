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
package vip.mate.member.member.application.command;

/**
 * C 端密码登录命令。
 *
 * <p>{@code account} 支持帐号名(username)或手机号(mobile)二者其一; 为兼容旧调用,
 * 若未传 {@code account} 则回退取 {@code mobile}。
 *
 * @param account  帐号名或手机号
 * @param mobile   手机号(兼容旧字段, 可空)
 * @param password 明文或 AES-CFB 密文密码
 * @param remember 是否"一周免登录"(true 延长 token 有效期)
 */
public record LoginCommand(
        String account,
        String mobile,
        String password,
        Boolean remember) {

    /** 归一化登录标识: account 优先, 回退 mobile。 */
    public String resolvedAccount() {
        if (account != null && !account.isBlank()) {
            return account.trim();
        }
        return mobile == null ? null : mobile.trim();
    }
}
