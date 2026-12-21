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

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.stp.StpUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vip.mate.base.result.PageResult;
import vip.mate.base.result.Result;
import vip.mate.member.common.MemberAuditRecorder;
import vip.mate.member.level.application.command.GrowthService;
import vip.mate.member.level.application.command.MemberLevelService;
import vip.mate.member.level.application.command.PointsService;
import vip.mate.member.level.domain.model.entity.MemberLevel;
import vip.mate.member.level.infrastructure.dao.po.PointsLogPO;
import vip.mate.member.member.application.command.MemberAdminService;
import vip.mate.member.member.application.command.MemberVipService;
import vip.mate.member.member.application.query.MemberQueryService;
import vip.mate.member.member.domain.model.entity.Member;
import vip.mate.member.member.domain.model.valobj.MemberQuery;
import vip.mate.member.member.infrastructure.dao.po.MemberLoginLogPO;
import vip.mate.member.signin.infrastructure.dao.po.SignInPO;

import java.util.List;

/**
 * 会员后台管理入口(/api/v1/member/admin)。
 *
 * <p>类级 {@code @SaCheckLogin} + 方法级 {@code @SaCheckPermission}, 权限键对齐
 * menu-manifest.yml 的 {@code member:*}。
 *
 * @author mateaix
 */
@RestController
@RequestMapping("/api/v1/member/admin")
@RequiredArgsConstructor
@SaCheckLogin
public class MemberAdminController {

    private final MemberQueryService queryService;
    private final MemberAdminService adminService;
    private final MemberVipService vipService;
    private final MemberLevelService levelService;
    private final MemberAuditRecorder auditRecorder;

    // ---- 会员 ----

    @GetMapping("/members")
    @SaCheckPermission("member:member:list")
    public Result<PageResult<Member>> pageMembers(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String levelId,
            @RequestParam(required = false) String beginDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        MemberQuery query = new MemberQuery(keyword, status, levelId, beginDate, endDate, pageNum, pageSize);
        return Result.ok(queryService.pageMembers(query));
    }

    @GetMapping("/members/{id}")
    @SaCheckPermission("member:member:list")
    public Result<Member> getMember(@PathVariable String id) {
        return Result.ok(queryService.findMember(id));
    }

    @PutMapping("/members/{id}/freeze")
    @SaCheckPermission("member:member:freeze")
    public Result<Void> freeze(@PathVariable String id) {
        adminService.freeze(id);
        auditRecorder.recordOperation("FREEZE_MEMBER", "冻结会员", "memberId=" + id);
        return Result.ok();
    }

    @PutMapping("/members/{id}/unfreeze")
    @SaCheckPermission("member:member:freeze")
    public Result<Void> unfreeze(@PathVariable String id) {
        adminService.unfreeze(id);
        auditRecorder.recordOperation("UNFREEZE_MEMBER", "解冻会员", "memberId=" + id);
        return Result.ok();
    }

    /** 设置/解除"下次登录强制改密"(沉睡导入账号加固)。 */
    @PutMapping("/members/{id}/require-pwd-change")
    @SaCheckPermission("member:member:edit")
    public Result<Void> markRequirePwdChange(@PathVariable String id,
                                            @RequestParam(defaultValue = "true") boolean required) {
        adminService.markRequirePwdChange(id, required);
        auditRecorder.recordOperation("REQUIRE_PWD_CHANGE",
                required ? "要求下次登录强制改密" : "解除强制改密", "memberId=" + id);
        return Result.ok();
    }

    /** 后台设置会员 VIP 到期时间(商城订单支付外的手动开通/清除)。 */
    @PutMapping("/members/{id}/vip")
    @SaCheckPermission("member:member:vip")
    public Result<Void> setVipExpire(@PathVariable String id,
                                     @RequestParam(required = false) String expireAt) {
        vipService.setVipExpire(id, expireAt);
        auditRecorder.recordOperation("SET_VIP_EXPIRE", "设置会员VIP到期时间",
                "memberId=" + id + ", expireAt=" + expireAt);
        return Result.ok();
    }

    @PostMapping("/members/{id}/points")
    @SaCheckPermission("member:member:points")
    public Result<PointsService.PointsResult> adjustPoints(@PathVariable String id,
                                                           @RequestParam int delta,
                                                           @RequestParam(required = false) String remark) {
        PointsService.PointsResult result = adminService.adjustPoints(id, delta, remark, currentOperator());
        auditRecorder.recordOperation("ADJUST_POINTS", "后台调整积分",
                "memberId=" + id + ", delta=" + delta + ", remark=" + remark);
        return Result.ok(result);
    }

    @PostMapping("/members/{id}/growth")
    @SaCheckPermission("member:member:growth")
    public Result<GrowthService.GrowthResult> adjustGrowth(@PathVariable String id,
                                                           @RequestParam int delta,
                                                           @RequestParam(required = false) String remark) {
        GrowthService.GrowthResult result = adminService.adjustGrowth(id, delta, remark, currentOperator());
        auditRecorder.recordOperation("ADJUST_GROWTH", "后台调整成长值(可触发定级)",
                "memberId=" + id + ", delta=" + delta + ", remark=" + remark);
        return Result.ok(result);
    }

    // ---- 等级 ----

    @GetMapping("/levels")
    @SaCheckPermission("member:level:list")
    public Result<List<MemberLevel>> listLevels() {
        return Result.ok(queryService.listLevels());
    }

    @PostMapping("/levels")
    @SaCheckPermission("member:level:add")
    public Result<String> createLevel(@RequestBody MemberLevelService.MemberLevelCommand command) {
        String id = levelService.create(command);
        auditRecorder.recordOperation("CREATE_LEVEL", "新增会员等级", levelParams(command));
        return Result.ok(id);
    }

    @PutMapping("/levels/{id}")
    @SaCheckPermission("member:level:edit")
    public Result<Void> updateLevel(@PathVariable String id,
                                    @RequestBody MemberLevelService.MemberLevelCommand command) {
        levelService.update(id, command);
        auditRecorder.recordOperation("UPDATE_LEVEL", "编辑会员等级", "id=" + id + ", " + levelParams(command));
        return Result.ok();
    }

    @DeleteMapping("/levels/{id}")
    @SaCheckPermission("member:level:delete")
    public Result<Void> deleteLevel(@PathVariable String id) {
        levelService.delete(id);
        auditRecorder.recordOperation("DELETE_LEVEL", "删除会员等级", "id=" + id);
        return Result.ok();
    }

    // ---- 签到记录 / 积分流水 ----

    @GetMapping("/sign-ins")
    @SaCheckPermission("member:signin:list")
    public Result<PageResult<SignInPO>> pageSignInRecords(
            @RequestParam(required = false) String memberId,
            @RequestParam(required = false) String beginDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return Result.ok(queryService.pageSignInRecords(memberId, beginDate, endDate, pageNum, pageSize));
    }

    @GetMapping("/points-logs")
    @SaCheckPermission("member:points:list")
    public Result<PageResult<PointsLogPO>> pagePointsLogs(
            @RequestParam(required = false) String memberId,
            @RequestParam(required = false) Integer changeType,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return Result.ok(queryService.pagePointsLogs(memberId, changeType, pageNum, pageSize));
    }

    // ---- 会员登录日志 ----

    @GetMapping("/login-logs")
    @SaCheckPermission("member:login:list")
    public Result<PageResult<MemberLoginLogPO>> pageLoginLogs(
            @RequestParam(required = false) String memberId,
            @RequestParam(required = false) String mobile,
            @RequestParam(required = false) String beginDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {
        return Result.ok(queryService.pageMemberLoginLogs(memberId, mobile, beginDate, endDate, pageNum, pageSize));
    }

    private static String currentOperator() {
        Object loginId = StpUtil.getLoginIdDefaultNull();
        return loginId == null ? null : loginId.toString();
    }

    private static String levelParams(MemberLevelService.MemberLevelCommand c) {
        return "name=" + c.name() + ", levelNo=" + c.levelNo() + ", growthThreshold=" + c.growthThreshold();
    }
}
