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
package vip.mate.system.cms.domain.model.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import vip.mate.base.model.entity.BaseEntity;

/** 首页导航宫格实体(mate_cms_nav)。 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class CmsNav extends BaseEntity {
    private String name;
    /** emoji 或图片URL */
    private String icon;
    private String url;
    private String description;
    /** 分组卡片名 */
    private String groupName;
    /** 0=内部路由 1=外链 */
    private Integer external;
    private Integer sort;
    /** 1=启用 0=停用 */
    private Integer status;

    public static CmsNav create(String name, String icon, String url, String description,
                                String groupName, Integer external, Integer sort, Integer status) {
        return CmsNav.builder()
                .name(name)
                .icon(icon)
                .url(url)
                .description(description)
                .groupName(groupName)
                .external(external == null ? 0 : external)
                .sort(sort == null ? 0 : sort)
                .status(status == null ? 1 : status)
                .build();
    }
}
