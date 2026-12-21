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
package vip.mate.member.member.trigger.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vip.mate.base.exception.BizException;
import vip.mate.base.result.Result;
import vip.mate.member.common.MemberAuditRecorder;
import vip.mate.member.common.StpMemberUtil;
import vip.mate.member.member.application.command.LoginCommand;
import vip.mate.member.member.application.command.MemberAuthService;
import vip.mate.member.member.application.command.RegisterCommand;
import vip.mate.member.member.infrastructure.dao.po.MemberLoginLogPO;

/**
 * C 端注册/登录入口(/api/v1/member/auth)。
 *
 * <p>免登录放行(单体在 MonolithSecurityConfig 白名单, 微服务在网关 public-paths),
 * 成功后返回独立的 member 会话 token。
 *
 * @author mateaix
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/member/auth")
@RequiredArgsConstructor
public class MemberAuthController {

    private final MemberAuthService authService;
    private final MemberAuditRecorder auditRecorder;

    /**
     * 注册。登录日志在 controller 层记录(service 为 @Transactional, 失败会回滚);
     * 失败仅落手机号 + 原因, 成功落完整会员信息。
     */
    @PostMapping("/register")
    public Result<MemberAuthService.MemberAuthResult> register(@RequestBody RegisterCommand command) {
        try {
            MemberAuthService.MemberAuthResult result = authService.register(command);
            auditRecorder.recordLoginSuccess(result.member(), MemberLoginLogPO.TYPE_REGISTER);
            return Result.ok(result);
        } catch (BizException e) {
            auditRecorder.recordLoginFail(command.mobile(), MemberLoginLogPO.TYPE_REGISTER, e.getMessage());
            throw e;
        }
    }

    @PostMapping("/login")
    public Result<MemberAuthService.MemberAuthResult> login(@RequestBody LoginCommand command) {
        try {
            MemberAuthService.MemberAuthResult result = authService.loginByAccount(command);
            auditRecorder.recordLoginSuccess(result.member(), MemberLoginLogPO.TYPE_PASSWORD);
            return Result.ok(result);
        } catch (BizException e) {
            auditRecorder.recordLoginFail(command.resolvedAccount(), MemberLoginLogPO.TYPE_PASSWORD, e.getMessage());
            throw e;
        }
    }

    /** 发送短信验证码(dev mock): 不真发, 固定码 123456 仅日志打印, 供前端倒计时。 */
    @PostMapping("/sms")
    public Result<Void> sendSms(@RequestBody(required = false) SmsRequest request) {
        String mobile = request == null ? null : request.mobile();
        log.info("[member] 短信验证码(mock) mobile={} code=123456", mobile);
        return Result.ok();
    }

    /** 会员退出登录(销毁 member realm 会话)。 */
    @PostMapping("/logout")
    public Result<Void> logout() {
        StpMemberUtil.logout();
        return Result.ok();
    }

    /** 短信发送请求体。 */
    public record SmsRequest(String mobile) {
    }
}
