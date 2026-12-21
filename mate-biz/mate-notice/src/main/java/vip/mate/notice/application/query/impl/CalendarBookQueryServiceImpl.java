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
package vip.mate.notice.application.query.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import vip.mate.notice.application.query.ICalendarBookQueryService;
import vip.mate.notice.infrastructure.dao.CalendarBookDao;
import vip.mate.notice.infrastructure.dao.po.CalendarBookPO;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CalendarBookQueryServiceImpl implements ICalendarBookQueryService {

    /** 内容表固定 98 本, 兜底轮换取模用 */
    private static final int POOL_SIZE = 98;

    private final CalendarBookDao calendarBookDao;

    @Override
    public BookOfDayView recommend(LocalDate date) {
        // 1) 出版纪念日: 只比"月-日", 忽略年份
        String mmdd = String.format("%02d-%02d", date.getMonthValue(), date.getDayOfMonth());
        List<CalendarBookPO> hits = calendarBookDao.selectByMonthDay(mmdd);
        if (!hits.isEmpty()) {
            List<BookItem> books = hits.stream()
                    .map(po -> BookItem.from(po, anniversaryYears(po, date)))
                    .toList();
            String message = String.format("今天是 %d 部经典作品的首版纪念日", books.size());
            return new BookOfDayView(date, "ANNIVERSARY", message, books);
        }

        // 2) 无命中: 按 epochDay 确定性取模 → 同一天结果稳定, 隔天自动轮换
        int rank = (int) Math.floorMod(date.toEpochDay(), POOL_SIZE) + 1;
        CalendarBookPO po = calendarBookDao.selectByRank(rank);
        if (po == null) {
            return new BookOfDayView(date, "EMPTY", "图书日历内容尚未导入", List.of());
        }
        return new BookOfDayView(date, "DAILY", "今日图书推荐", List.of(BookItem.from(po, null)));
    }

    /** 从 first_publish_date(yyyy-MM-dd) 前缀提取年份, 计算距今年数; 解析失败返回 null */
    private Integer anniversaryYears(CalendarBookPO po, LocalDate date) {
        String d = po.getFirstPublishDate();
        if (d == null || d.length() < 4) {
            return null;
        }
        try {
            return date.getYear() - Integer.parseInt(d.substring(0, 4));
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
