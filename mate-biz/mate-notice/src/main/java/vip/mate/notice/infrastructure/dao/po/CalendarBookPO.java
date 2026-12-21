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
package vip.mate.notice.infrastructure.dao.po;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 图书日历内容 近100年 — 静态内容表, 由 Flyway V1.8.4 从复核清单导入。
 * first_publish_date 粒度混合(多为 yyyy-MM-dd, 少数仅 yyyy / yyyy-MM), 查询侧按字符串处理。
 */
@Data
@TableName("mate_calendar_book")
public class CalendarBookPO {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 排名 1..98, 唯一 */
    private Integer rankNo;

    private String bookName;

    private String author;

    /** 首次出版日期, 原始字符串(可能仅到年/月) */
    private String firstPublishDate;

    private String publishYear;

    /** 国家/地区 */
    private String region;

    private BigDecimal doubanScore;

    /** 50字以内简介 */
    private String summary;

    /** 适合日历展示的一句话文案 */
    private String calendarCopy;

    private String doubanUrl;

    /** 复核结论(一致/待补录) */
    private String reviewConclusion;

    /** 复核精确日期 */
    private String reviewExactDate;

    /** 复核日期粒度(日/月/年) */
    private String reviewDateGranularity;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @TableLogic
    @TableField(select = false)
    private Integer deleted;
}
