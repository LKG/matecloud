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
package vip.mate.notice.infrastructure.dao;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import vip.mate.notice.infrastructure.dao.po.CalendarBookPO;

import java.util.List;

@Mapper
public interface CalendarBookDao extends BaseMapper<CalendarBookPO> {

    /**
     * 出版纪念日匹配 — 只比"月-日", 忽略年份。
     * 仅精确到日的行参与: CHAR_LENGTH=10 过滤掉只到年/月的数据(如 "1987" / "1927-07")。
     */
    @Select("SELECT * FROM mate_calendar_book WHERE deleted = 0 "
            + "AND CHAR_LENGTH(first_publish_date) = 10 "
            + "AND RIGHT(first_publish_date, 5) = #{mmdd} "
            + "ORDER BY rank_no ASC")
    List<CalendarBookPO> selectByMonthDay(@Param("mmdd") String mmdd);

    /** 按排名取书 — 无纪念日命中时的"每日一荐"确定性兜底 */
    @Select("SELECT * FROM mate_calendar_book WHERE deleted = 0 AND rank_no = #{rankNo} LIMIT 1")
    CalendarBookPO selectByRank(@Param("rankNo") int rankNo);
}
