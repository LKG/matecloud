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
package vip.mate.notice.application.query;

import vip.mate.notice.infrastructure.dao.po.CalendarMoviePO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 电影日历读侧 — 按日期推荐。
 */
public interface ICalendarMovieQueryService {

    /**
     * 指定日期(默认当天)的电影推荐。
     * <p>
     * 规则: 先按"月-日"匹配上映纪念日(忽略年份), 命中则返回全部(ANNIVERSARY);
     * 无命中时按日期确定性取一部(每日一荐 DAILY), 保证同一天结果稳定、不同天轮换。
     */
    MovieOfDayView recommend(LocalDate date);

    /** 单日推荐结果。 */
    record MovieOfDayView(
            LocalDate date,
            /** ANNIVERSARY=上映纪念日命中; DAILY=无命中时的每日一荐兜底 */
            String mode,
            String message,
            List<MovieItem> movies) {
    }

    /** 推荐影片条目。 */
    record MovieItem(
            Integer rankNo,
            String movieName,
            String director,
            String firstReleaseDate,
            String region,
            BigDecimal doubanScore,
            String summary,
            String calendarCopy,
            String doubanUrl,
            /** 距今年数(纪念日模式有值, 兜底模式为 null) */
            Integer anniversaryYears) {

        public static MovieItem from(CalendarMoviePO po, Integer anniversaryYears) {
            return new MovieItem(
                    po.getRankNo(),
                    po.getMovieName(),
                    po.getDirector(),
                    po.getFirstReleaseDate(),
                    po.getRegion(),
                    po.getDoubanScore(),
                    po.getSummary(),
                    po.getCalendarCopy(),
                    po.getDoubanUrl(),
                    anniversaryYears);
        }
    }
}
