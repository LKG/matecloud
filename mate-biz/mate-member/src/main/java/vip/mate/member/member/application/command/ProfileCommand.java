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

import java.time.LocalDate;

/**
 * 个人中心资料更新命令(仅覆盖允许自助修改的字段, null 表示不改动)。
 *
 * @param nickname 昵称
 * @param avatar   头像 URL
 * @param gender   性别 0未知/1男/2女
 * @param birthday 生日
 * @param email    邮箱
 * @param qq       QQ 号
 */
public record ProfileCommand(
        String nickname,
        String avatar,
        Integer gender,
        LocalDate birthday,
        String email,
        String qq) {
}
