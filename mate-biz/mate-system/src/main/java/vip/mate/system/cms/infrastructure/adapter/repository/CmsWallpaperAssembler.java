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
package vip.mate.system.cms.infrastructure.adapter.repository;

import vip.mate.system.cms.domain.model.entity.CmsWallpaper;
import vip.mate.system.cms.infrastructure.dao.po.CmsWallpaperPO;

/** 壁纸 PO &lt;-&gt; 实体转换。 */
public final class CmsWallpaperAssembler {

    private CmsWallpaperAssembler() {
    }

    public static CmsWallpaperPO toPO(CmsWallpaper e) {
        CmsWallpaperPO po = new CmsWallpaperPO();
        po.setId(e.getId());
        po.setName(e.getName());
        po.setUrl(e.getUrl());
        po.setCategory(e.getCategory());
        po.setSort(e.getSort());
        po.setStatus(e.getStatus());
        po.setRemark(e.getRemark());
        return po;
    }

    public static CmsWallpaper toEntity(CmsWallpaperPO po) {
        return CmsWallpaper.builder()
                .id(po.getId())
                .name(po.getName())
                .url(po.getUrl())
                .category(po.getCategory())
                .sort(po.getSort())
                .status(po.getStatus())
                .remark(po.getRemark())
                .createdAt(po.getCreatedAt())
                .updatedAt(po.getUpdatedAt())
                .build();
    }
}
