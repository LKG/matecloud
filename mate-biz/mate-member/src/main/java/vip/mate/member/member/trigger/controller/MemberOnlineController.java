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

import cn.dev33.satoken.SaManager;
import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.session.SaSession;
import cn.dev33.satoken.stp.StpLogic;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import vip.mate.base.result.Result;
import vip.mate.member.common.StpMemberUtil;

import java.text.SimpleDateFormat;
import java.util.*;

/**
 * 在线会员管理 —— 基于 Sa-Token 会员独立会话(loginType = "member")。
 *
 * <p>归属会员模块: 直接用本模块的 {@link StpMemberUtil#STP_LOGIC} 扫描 C 端会员会话,
 * 与 B 端 admin 默认 realm 彻底隔离。会话档案(nickname/username/mobile)由
 * {@code MemberAuthService} 登录时通过 {@code StpMemberUtil.stampProfile} 写入;
 * 早于该功能登录的历史会话取不到档案, 前端回退展示 memberId。
 *
 * <p>类级 {@code @SaCheckLogin}(admin 后台会话) + 方法级 {@code @SaCheckPermission},
 * 权限键对齐 menu-manifest.yml 的 {@code member:online:*}。
 *
 * @author mateaix
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/member/admin/online")
@SaCheckLogin
public class MemberOnlineController {

    /** C 端会员独立账号体系, 与登录侧共享同一 StpLogic。 */
    private static final StpLogic MEMBER = StpMemberUtil.STP_LOGIC;

    /**
     * 在线会员列表
     */
    @GetMapping
    @SaCheckPermission("member:online:list")
    public Result<Map<String, Object>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int pageNum,
            @RequestParam(defaultValue = "20") int pageSize) {

        List<String> sessionIds = MEMBER.searchSessionId("", 0, -1, false);

        List<Map<String, Object>> members = new ArrayList<>();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        Set<String> seenLoginIds = new HashSet<>();

        for (String sessionId : sessionIds) {
            try {
                SaSession session;
                try { session = MEMBER.getSessionBySessionId(sessionId); }
                catch (Exception ignored) { continue; }
                if (session == null) continue;

                String loginId = String.valueOf(session.getLoginId());
                // 去重: 同一会员多设备只显示一次
                if (seenLoginIds.contains(loginId)) continue;
                seenLoginIds.add(loginId);

                String nickname = session.getString("nickname");
                String username = session.getString("username");
                String mobile = session.getString("mobile");

                // 关键词过滤(昵称/用户名/手机号/会员ID)
                if (keyword != null && !keyword.isBlank()) {
                    String kw = keyword.toLowerCase();
                    boolean match = (nickname != null && nickname.toLowerCase().contains(kw))
                            || (username != null && username.toLowerCase().contains(kw))
                            || (mobile != null && mobile.toLowerCase().contains(kw))
                            || loginId.contains(kw);
                    if (!match) continue;
                }

                // 该会员所有仍有效的 token(多设备), 取剩余有效期最大的作为代表(最新登录设备)
                List<String> tokens = MEMBER.getTokenValueListByLoginId(loginId);
                int activeCount = 0;
                String freshestToken = null;
                long maxTimeout = -1;
                for (String t : tokens) {
                    long to;
                    try { to = MEMBER.getTokenTimeout(t); }
                    catch (Exception ignored) { continue; }
                    if (to > 0) {
                        activeCount++;
                        if (to > maxTimeout) {
                            maxTimeout = to;
                            freshestToken = t;
                        }
                    }
                }
                // 无有效 token 的僵尸账号会话直接跳过(只展示真正在线)
                if (activeCount == 0) continue;

                // 登录时间: 用最新 token 推算(now - 已用时长)
                long configTimeout = SaManager.getConfig().getTimeout();
                long loginMillis;
                if (freshestToken != null && maxTimeout > 0 && configTimeout > 0) {
                    long elapsedSec = Math.max(0, configTimeout - maxTimeout);
                    loginMillis = System.currentTimeMillis() - elapsedSec * 1000L;
                } else {
                    loginMillis = session.getCreateTime();
                }

                Map<String, Object> member = new LinkedHashMap<>();
                member.put("memberId", loginId);
                member.put("nickname", nickname != null ? nickname : "");
                member.put("username", username != null ? username : "");
                member.put("mobile", maskMobile(mobile));
                member.put("tokenCount", activeCount);
                member.put("tokenValue", freshestToken != null ? freshestToken : "");
                member.put("loginTime", sdf.format(new Date(loginMillis)));
                member.put("timeout", maxTimeout);
                members.add(member);
            } catch (Exception e) {
                log.debug("Skip invalid member session: {}", sessionId);
            }
        }

        // 按登录时间倒序
        members.sort((a, b) -> String.valueOf(b.get("loginTime")).compareTo(String.valueOf(a.get("loginTime"))));

        // 手动分页
        int total = members.size();
        int from = Math.min((pageNum - 1) * pageSize, total);
        int to = Math.min(from + pageSize, total);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("list", members.subList(from, to));
        result.put("total", total);
        return Result.ok(result);
    }

    /**
     * 手机号脱敏: 保留前 3 后 4, 中间掩码; 长度不足则整体掩码。
     * 仅用于响应输出, keyword 匹配仍基于完整号码(见上)。
     */
    private static String maskMobile(String mobile) {
        if (mobile == null || mobile.isEmpty()) return "";
        String d = mobile.trim();
        return d.length() >= 7 ? d.substring(0, 3) + "****" + d.substring(d.length() - 4) : "****";
    }

    /**
     * 强制下线(按会员 id 踢出所有设备)
     */
    @PostMapping("/{memberId}/kick")
    @SaCheckPermission("member:online:kick")
    public Result<Void> kick(@PathVariable String memberId) {
        MEMBER.kickout(memberId);
        log.info("[member-admin] Kicked member offline: memberId={}", memberId);
        return Result.ok();
    }

    /**
     * 踢出指定 token(单设备)
     */
    @PostMapping("/kick-token")
    @SaCheckPermission("member:online:kick")
    public Result<Void> kickToken(@RequestParam String tokenValue) {
        MEMBER.kickoutByTokenValue(tokenValue);
        log.info("[member-admin] Kicked member token offline: {}", tokenValue);
        return Result.ok();
    }
}
