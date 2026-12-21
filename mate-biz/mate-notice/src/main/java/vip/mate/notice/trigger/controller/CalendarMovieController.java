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

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import vip.mate.base.result.Result;
import vip.mate.notice.application.query.ICalendarBookQueryService;
import vip.mate.notice.application.query.ICalendarBookQueryService.BookOfDayView;
import vip.mate.notice.application.query.ICalendarMovieQueryService;
import vip.mate.notice.application.query.ICalendarMovieQueryService.MovieOfDayView;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/**
 * 电影日历 — 按日期推荐(内容源: TOP300 复核清单, Flyway V1.7.0 导入)。
 */
@RestController
@RequestMapping("/api/v1/calendar")
@RequiredArgsConstructor
public class CalendarMovieController {

    private final ICalendarMovieQueryService calendarMovieQueryService;
    private final ICalendarBookQueryService calendarBookQueryService;

    /**
     * 当天电影推荐。可传 date(yyyy-MM-dd) 查询指定日期, 默认今天。
     * 匹配规则: 按"月-日"命中上映纪念日(忽略年份), 无命中则每日一荐兜底。
     * 参数手动解析: notice 无全局异常处理器, 避免绑定异常直接 500。
     */
    @GetMapping("/movie/today")
    public Result<MovieOfDayView> today(@RequestParam(required = false) String date) {
        LocalDate day = LocalDate.now();
        if (date != null && !date.isBlank()) {
            try {
                day = LocalDate.parse(date.trim());
            } catch (DateTimeParseException e) {
                return Result.fail("NTCA001", "日期格式非法, 应为 yyyy-MM-dd: " + date);
            }
        }
        return Result.ok(calendarMovieQueryService.recommend(day));
    }

    /**
     * 当天图书推荐。规则与电影一致: 按"月-日"命中出版纪念日, 无命中每日一荐兜底。
     */
    @GetMapping("/book/today")
    public Result<BookOfDayView> bookToday(@RequestParam(required = false) String date) {
        LocalDate day = LocalDate.now();
        if (date != null && !date.isBlank()) {
            try {
                day = LocalDate.parse(date.trim());
            } catch (DateTimeParseException e) {
                return Result.fail("NTCA001", "日期格式非法, 应为 yyyy-MM-dd: " + date);
            }
        }
        return Result.ok(calendarBookQueryService.recommend(day));
    }
}
