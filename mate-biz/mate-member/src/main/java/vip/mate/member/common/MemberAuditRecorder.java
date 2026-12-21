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
 * distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package vip.mate.member.common;

import cn.dev33.satoken.stp.StpUtil;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import vip.mate.member.member.domain.model.entity.Member;
import vip.mate.member.member.infrastructure.dao.MemberLoginLogDao;
import vip.mate.member.member.infrastructure.dao.MemberOperationLogDao;
import vip.mate.member.member.infrastructure.dao.po.MemberLoginLogPO;
import vip.mate.member.member.infrastructure.dao.po.MemberOperationLogPO;

/**
 * 会员审计落库器 —— best-effort 写两张共享/专属日志表。
 *
 * <p>登录日志写 {@code mate_member_login_log}; 后台操作日志写 mate-system 拥有的共享表
 * {@code mate_operation_log}。与 mate-auth 直接写 {@code mate_login_log} 的先例一致,
 * mate-member 不依赖 mate-system, 仅按列名对齐落库, 由 mate-system 统一只读消费。
 *
 * <p>所有方法整体 try/catch: 审计失败绝不影响主业务(登录/调整)。IP/UA 从当前请求线程的
 * {@link RequestContextHolder} 捕获, 因此必须在请求线程同步调用(勿置于 @Async)。
 *
 * @author mateaix
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MemberAuditRecorder {

    private static final String MODULE = "MEMBER";

    private final MemberLoginLogDao loginLogDao;
    private final MemberOperationLogDao operationLogDao;

    /** 记录一次会员登录/注册成功。 */
    public void recordLoginSuccess(Member member, String loginType) {
        if (member == null) {
            return;
        }
        try {
            MemberLoginLogPO po = baseLogin(member.getMobile(), loginType);
            po.setMemberId(member.getId());
            po.setMemberNo(member.getMemberNo());
            po.setNickname(member.getNickname());
            po.setStatus(0);
            loginLogDao.insert(po);
        } catch (Exception e) {
            log.warn("[member] 登录日志落库失败(成功): {}", e.getMessage());
        }
    }

    /** 记录一次会员登录/注册失败(账号可能不存在, 仅有手机号与原因)。 */
    public void recordLoginFail(String mobile, String loginType, String failMsg) {
        try {
            MemberLoginLogPO po = baseLogin(mobile, loginType);
            po.setStatus(1);
            po.setFailMsg(safeTrunc(failMsg, 256));
            loginLogDao.insert(po);
        } catch (Exception e) {
            log.warn("[member] 登录日志落库失败(失败): {}", e.getMessage());
        }
    }

    /**
     * 记录一次后台操作(调整积分/成长值、等级 CRUD、冻结解冻等)到共享操作日志表。
     *
     * @param operationType 操作类型, 如 ADJUST_POINTS / ADJUST_GROWTH / CREATE_LEVEL ...
     * @param description   可读描述
     * @param requestParams 关键入参(已序列化的短字符串, 不含敏感值)
     */
    public void recordOperation(String operationType, String description, String requestParams) {
        try {
            MemberOperationLogPO po = new MemberOperationLogPO();
            HttpServletRequest req = currentRequest();
            if (req != null) {
                po.setClientIp(extractClientIp(req));
                po.setUserAgent(safeTrunc(req.getHeader("User-Agent"), 500));
                po.setRequestMethod(safeTrunc(req.getMethod(), 16));
                po.setRequestUrl(safeTrunc(req.getRequestURI(), 512));
            }
            Object loginId = StpUtil.getLoginIdDefaultNull();
            if (loginId != null) {
                po.setUserId(loginId.toString());
                Object sessionName = StpUtil.getSession().get("username");
                if (sessionName != null) {
                    po.setUsername(sessionName.toString());
                }
            }
            po.setModule(MODULE);
            po.setOperationType(safeTrunc(operationType, 32));
            po.setDescription(safeTrunc(description, 200));
            po.setRequestParams(safeTrunc(requestParams, 2000));
            po.setStatus(0);
            po.setDuration(0L);
            operationLogDao.insert(po);
        } catch (Exception e) {
            log.warn("[member] 操作日志落库失败({}): {}", operationType, e.getMessage());
        }
    }

    private MemberLoginLogPO baseLogin(String mobile, String loginType) {
        MemberLoginLogPO po = new MemberLoginLogPO();
        po.setMobile(mobile);
        po.setLoginType(loginType);
        HttpServletRequest req = currentRequest();
        if (req != null) {
            po.setClientIp(extractClientIp(req));
            po.setUserAgent(safeTrunc(req.getHeader("User-Agent"), 512));
        }
        return po;
    }

    private HttpServletRequest currentRequest() {
        var attrs = RequestContextHolder.getRequestAttributes();
        return attrs instanceof ServletRequestAttributes sra ? sra.getRequest() : null;
    }

    private String extractClientIp(HttpServletRequest req) {
        for (String h : new String[]{"X-Forwarded-For", "X-Real-IP", "Proxy-Client-IP"}) {
            String v = req.getHeader(h);
            if (v != null && !v.isBlank() && !"unknown".equalsIgnoreCase(v)) {
                int comma = v.indexOf(',');
                return safeTrunc(comma > 0 ? v.substring(0, comma).trim() : v.trim(), 64);
            }
        }
        return safeTrunc(req.getRemoteAddr(), 64);
    }

    private static String safeTrunc(String v, int max) {
        if (v == null) {
            return null;
        }
        return v.length() <= max ? v : v.substring(0, max);
    }
}
