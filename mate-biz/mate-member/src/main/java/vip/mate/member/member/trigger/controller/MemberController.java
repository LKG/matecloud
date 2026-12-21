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

import cn.dev33.satoken.stp.StpUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vip.mate.base.exception.BizException;
import vip.mate.base.result.Result;
import vip.mate.member.common.StpMemberUtil;
import vip.mate.member.member.application.command.MemberAuthService;
import vip.mate.member.member.application.command.MemberVipService;
import vip.mate.member.member.application.command.ProfileCommand;
import vip.mate.member.member.application.query.MemberQueryService;
import vip.mate.member.member.domain.model.entity.Member;
import vip.mate.member.level.domain.model.entity.MemberLevel;
import vip.mate.member.signin.application.command.SignInService;
import vip.mate.member.types.exception.MemberErrorCode;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * C 端会员自助入口(/api/v1/member) —— 个人信息、每日签到。
 *
 * <p>会员 id 优先取 member 独立会话({@link StpMemberUtil}); 单体联调允许 B 端 admin
 * 会话携带 {@code memberId} 参数冒烟。
 *
 * @author mateaix
 */
@RestController
@RequestMapping("/api/v1/member")
@RequiredArgsConstructor
public class MemberController {

    private final MemberQueryService queryService;
    private final SignInService signInService;
    private final MemberAuthService authService;
    private final MemberVipService vipService;

    @GetMapping("/info")
    public Result<Member> info(@RequestParam(required = false) String memberId) {
        String id = resolveMemberId(memberId);
        Member member = queryService.findMember(id);
        return member == null ? Result.fail(MemberErrorCode.MEMBER_NOT_FOUND) : Result.ok(member);
    }

    /** 等级体系为公开配置(个人中心星级/等级说明展示), 无需会员会话。 */
    @GetMapping("/levels")
    public Result<List<MemberLevel>> levels() {
        return Result.ok(queryService.listLevels());
    }

    /** 个人中心: 更新资料。 */
    @PutMapping("/profile")
    public Result<Member> updateProfile(@RequestBody ProfileCommand command,
                                        @RequestParam(required = false) String memberId) {
        return Result.ok(authService.updateProfile(resolveMemberId(memberId), command));
    }

    /** 个人中心: 修改密码(兼容历史 MD5 旧密码, 成功后清除强制改密标记)。 */
    @PutMapping("/password")
    public Result<Void> changePassword(@RequestBody ChangePasswordCommand command,
                                       @RequestParam(required = false) String memberId) {
        authService.changePassword(resolveMemberId(memberId), command.oldPassword(), command.newPassword());
        return Result.ok();
    }

    @PostMapping("/sign-in")
    public Result<SignInService.SignInResult> signIn(@RequestParam(required = false) String memberId) {
        return Result.ok(signInService.signIn(resolveMemberId(memberId)));
    }

    /** C 端首页日历卡: 某月我的签到日(month=yyyy-MM, 缺省当月)。 */
    @GetMapping("/sign-ins")
    public Result<List<SignInService.SignInDay>> signInCalendar(@RequestParam(required = false) String month,
                                                                @RequestParam(required = false) String memberId) {
        YearMonth ym = (month == null || month.isBlank()) ? YearMonth.now() : YearMonth.parse(month);
        return Result.ok(signInService.monthDays(resolveMemberId(memberId), ym));
    }

    /** 补签: 消耗 1 张补签卡回填本月漏签日(不产生积分/成长值)。 */
    @PostMapping("/sign-in/makeup")
    public Result<SignInService.SignInResult> makeUpSignIn(@RequestBody MakeUpCommand command,
                                                           @RequestParam(required = false) String memberId) {
        LocalDate date;
        try {
            date = LocalDate.parse(command.date());
        } catch (Exception e) {
            throw new BizException(MemberErrorCode.MAKEUP_DATE_INVALID);
        }
        return Result.ok(signInService.makeUpSignIn(resolveMemberId(memberId), date));
    }

    /** 积分兑换补签卡(默认 200 分/张, mate.member.makeup-card.points 可配)。 */
    @PostMapping("/makeup-card/exchange")
    public Result<MemberVipService.MakeupExchangeResult> exchangeMakeupCard(
            @RequestParam(required = false) String memberId) {
        return Result.ok(vipService.exchangeMakeupCard(resolveMemberId(memberId)));
    }

    /** 改密请求体。 */
    public record ChangePasswordCommand(String oldPassword, String newPassword) {
    }

    /** 补签请求体(date=yyyy-MM-dd)。 */
    public record MakeUpCommand(String date) {
    }

    private static String resolveMemberId(String memberId) {
        // 首选 member realm 会话(C 端个人中心)
        String fromMember = StpMemberUtil.getLoginIdOrNull();
        if (fromMember != null) {
            return fromMember;
        }
        // 兼容: 后台 admin 会话携带 memberId 冒烟/查看
        if (StpUtil.isLogin() && memberId != null && !memberId.isBlank()) {
            return memberId;
        }
        throw new BizException(MemberErrorCode.MEMBER_NOT_FOUND.getCode(), "请先登录会员");
    }
}
