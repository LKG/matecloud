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
 * C 端注册命令。
 *
 * @param mobile              手机号(必填, 唯一)
 * @param password            密码(明文或 AES-CFB 密文, 6-20 位)
 * @param username            帐号名(可空; 空则按 {@link #registerType} 前缀 + 手机号自动生成)
 * @param nickname            昵称(可选, 缺省取手机号后 4 位)
 * @param registerSource      注册来源(H5/APP/...)
 * @param email               邮箱(可选)
 * @param referee             推荐人(可选)
 * @param qq                  QQ 号(可选)
 * @param channel             渠道原样保留(web 等)
 * @param registerType        注册方式: QUICK/WECHAT_MP/BAIDU/QQ/MANUAL, 决定自动账号前缀
 * @param captchaVerification 图形验证码校验令牌
 * @param smsCode             短信验证码
 */
public record RegisterCommand(
        String mobile,
        String password,
        String username,
        String nickname,
        String registerSource,
        String email,
        String referee,
        String qq,
        String channel,
        String registerType,
        String captchaVerification,
        String smsCode) {
}
