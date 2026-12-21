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
import vip.mate.notice.application.query.ICalendarMovieQueryService;
import vip.mate.notice.infrastructure.dao.CalendarMovieDao;
import vip.mate.notice.infrastructure.dao.po.CalendarMoviePO;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CalendarMovieQueryServiceImpl implements ICalendarMovieQueryService {

    /** 内容表固定 300 部, 兜底轮换取模用 */
    private static final int POOL_SIZE = 300;

    private final CalendarMovieDao calendarMovieDao;

    @Override
    public MovieOfDayView recommend(LocalDate date) {
        // 1) 上映纪念日: 只比"月-日", 忽略年份 (如 12-20 命中 1946《生活多美好》/1997《美丽人生》)
        String mmdd = String.format("%02d-%02d", date.getMonthValue(), date.getDayOfMonth());
        List<CalendarMoviePO> hits = calendarMovieDao.selectByMonthDay(mmdd);
        if (!hits.isEmpty()) {
            List<MovieItem> movies = hits.stream()
                    .map(po -> MovieItem.from(po, anniversaryYears(po, date)))
                    .toList();
            String message = String.format("今天是 %d 部经典电影的上映纪念日", movies.size());
            return new MovieOfDayView(date, "ANNIVERSARY", message, movies);
        }

        // 2) 无命中: 按 epochDay 确定性取模 → 同一天结果稳定, 隔天自动轮换
        int rank = (int) Math.floorMod(date.toEpochDay(), POOL_SIZE) + 1;
        CalendarMoviePO po = calendarMovieDao.selectByRank(rank);
        if (po == null) {
            // 内容表未导入(迁移未执行)时的空态, 不抛 500
            return new MovieOfDayView(date, "EMPTY", "电影日历内容尚未导入", List.of());
        }
        return new MovieOfDayView(date, "DAILY", "今日电影推荐", List.of(MovieItem.from(po, null)));
    }

    /** 从 first_release_date(yyyy-MM-dd) 前缀提取年份, 计算距今年数; 解析失败返回 null */
    private Integer anniversaryYears(CalendarMoviePO po, LocalDate date) {
        String d = po.getFirstReleaseDate();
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
