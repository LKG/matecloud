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

/** 首页壁纸实体(mate_cms_wallpaper)。 */
@Data
@SuperBuilder
@NoArgsConstructor
@EqualsAndHashCode(callSuper = true)
public class CmsWallpaper extends BaseEntity {
    private String name;
    private String url;
    private String category;
    private Integer sort;
    /** 1=启用 0=停用 */
    private Integer status;
    private String remark;

    public static CmsWallpaper create(String name, String url, String category,
                                      Integer sort, Integer status, String remark) {
        return CmsWallpaper.builder()
                .name(name)
                .url(url)
                .category(category)
                .sort(sort == null ? 0 : sort)
                .status(status == null ? 1 : status)
                .remark(remark)
                .build();
    }
}
