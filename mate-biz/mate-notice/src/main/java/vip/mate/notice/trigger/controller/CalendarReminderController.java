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
package vip.mate.notice.trigger.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vip.mate.base.constant.AuthHeaders;
import vip.mate.base.result.Result;
import vip.mate.notice.infrastructure.dao.CalendarReminderDao;
import vip.mate.notice.infrastructure.dao.po.CalendarReminderPO;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;

/**
 * 日历提醒 — 登录用户自定义提醒日期/时间。
 *
 * <p>归属用户来自网关注入的 {@link AuthHeaders#USER_ID}（单体模式由 MonolithHeaderRelayFilter 注入）。
 * 本路径 {@code /api/v1/calendar/reminder/**} 保留 NoticeAuthInterceptor 校验, 故必定携带身份头。
 * 参数手动解析: notice 无全局异常处理器, 避免绑定异常直接 500。
 */
@RestController
@RequestMapping("/api/v1/calendar/reminder")
@RequiredArgsConstructor
public class CalendarReminderController {

    private static final List<String> REPEATS = List.of("NONE", "DAILY", "WEEKLY", "MONTHLY", "YEARLY");

    private final CalendarReminderDao calendarReminderDao;

    /** 新建/更新入参。日期 yyyy-MM-dd, 时间 ISO 或 yyyy-MM-dd HH:mm。 */
    public record ReminderForm(String title, String content, String remindDate, String remindTime,
                               String repeatType, String color) {
    }

    /** 列出当前用户提醒, 可选按年月过滤。 */
    @GetMapping("/list")
    public Result<List<CalendarReminderPO>> list(
            @RequestHeader(value = AuthHeaders.USER_ID, required = false) Long userId,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) Integer month) {
        if (userId == null) {
            return Result.fail("NTCB001", "未识别登录身份");
        }
        LambdaQueryWrapper<CalendarReminderPO> q = new LambdaQueryWrapper<CalendarReminderPO>()
                .eq(CalendarReminderPO::getUserId, userId)
                .orderByAsc(CalendarReminderPO::getRemindDate)
                .orderByAsc(CalendarReminderPO::getRemindTime);
        if (year != null) {
            q.apply("YEAR(remind_date) = {0}", year);
            if (month != null) {
                q.apply("MONTH(remind_date) = {0}", month);
            }
        }
        return Result.ok(calendarReminderDao.selectList(q));
    }

    @PostMapping
    public Result<CalendarReminderPO> create(
            @RequestHeader(value = AuthHeaders.USER_ID, required = false) Long userId,
            @RequestBody ReminderForm form) {
        if (userId == null) {
            return Result.fail("NTCB001", "未识别登录身份");
        }
        if (form.title() == null || form.title().isBlank()) {
            return Result.fail("NTCA001", "提醒标题不能为空");
        }
        LocalDate date = parseDate(form.remindDate());
        if (date == null) {
            return Result.fail("NTCA001", "提醒日期非法, 应为 yyyy-MM-dd");
        }
        CalendarReminderPO po = new CalendarReminderPO();
        po.setUserId(userId);
        applyForm(po, form, date);
        po.setDone(0);
        calendarReminderDao.insert(po);
        return Result.ok(po);
    }

    @PutMapping("/{id}")
    public Result<CalendarReminderPO> update(
            @RequestHeader(value = AuthHeaders.USER_ID, required = false) Long userId,
            @PathVariable Long id,
            @RequestBody ReminderForm form) {
        if (userId == null) {
            return Result.fail("NTCB001", "未识别登录身份");
        }
        CalendarReminderPO po = ownOr404(userId, id);
        if (po == null) {
            return Result.fail("NTCB002", "提醒不存在或无权限");
        }
        LocalDate date = parseDate(form.remindDate());
        if (date == null) {
            return Result.fail("NTCA001", "提醒日期非法, 应为 yyyy-MM-dd");
        }
        applyForm(po, form, date);
        calendarReminderDao.updateById(po);
        return Result.ok(po);
    }

    /** 切换完成状态。 */
    @PutMapping("/{id}/toggle")
    public Result<CalendarReminderPO> toggle(
            @RequestHeader(value = AuthHeaders.USER_ID, required = false) Long userId,
            @PathVariable Long id) {
        if (userId == null) {
            return Result.fail("NTCB001", "未识别登录身份");
        }
        CalendarReminderPO po = ownOr404(userId, id);
        if (po == null) {
            return Result.fail("NTCB002", "提醒不存在或无权限");
        }
        po.setDone(po.getDone() != null && po.getDone() == 1 ? 0 : 1);
        calendarReminderDao.updateById(po);
        return Result.ok(po);
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(
            @RequestHeader(value = AuthHeaders.USER_ID, required = false) Long userId,
            @PathVariable Long id) {
        if (userId == null) {
            return Result.fail("NTCB001", "未识别登录身份");
        }
        CalendarReminderPO po = ownOr404(userId, id);
        if (po == null) {
            return Result.fail("NTCB002", "提醒不存在或无权限");
        }
        calendarReminderDao.deleteById(id);
        return Result.ok();
    }

    // ---- helpers ----

    private CalendarReminderPO ownOr404(Long userId, Long id) {
        CalendarReminderPO po = calendarReminderDao.selectById(id);
        if (po == null || !po.getUserId().equals(userId)) {
            return null;
        }
        return po;
    }

    private void applyForm(CalendarReminderPO po, ReminderForm form, LocalDate date) {
        po.setTitle(form.title().trim());
        po.setContent(form.content());
        po.setRemindDate(date);
        po.setRemindTime(parseDateTime(form.remindTime()));
        String rt = form.repeatType() == null ? "NONE" : form.repeatType().trim().toUpperCase();
        po.setRepeatType(REPEATS.contains(rt) ? rt : "NONE");
        po.setColor(form.color());
    }

    private LocalDate parseDate(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(s.trim());
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** 接受 "yyyy-MM-dd HH:mm[:ss]" 或 ISO "yyyy-MM-ddTHH:mm[:ss]"; 空/非法返回 null。 */
    private LocalDateTime parseDateTime(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        String t = s.trim().replace(' ', 'T');
        try {
            if (t.length() == 16) {
                t = t + ":00";
            }
            return LocalDateTime.parse(t);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
