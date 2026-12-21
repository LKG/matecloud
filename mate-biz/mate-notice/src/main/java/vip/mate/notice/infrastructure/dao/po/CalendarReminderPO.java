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

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 日历提醒 — 登录用户自定义, 归属 user_id 由网关注入身份头解析 (Flyway V1.8.5)。
 */
@Data
@TableName("mate_calendar_reminder")
public class CalendarReminderPO {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 归属用户 (X-User-Id) */
    private Long userId;

    private String title;

    private String content;

    /** 提醒日期 */
    private LocalDate remindDate;

    /** 提醒时间点(可空, 仅标日) */
    private LocalDateTime remindTime;

    /** NONE/DAILY/WEEKLY/MONTHLY/YEARLY */
    private String repeatType;

    private String color;

    /** 0 未完成 / 1 已完成 */
    private Integer done;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @TableLogic
    @TableField(select = false)
    private Integer deleted;
}
