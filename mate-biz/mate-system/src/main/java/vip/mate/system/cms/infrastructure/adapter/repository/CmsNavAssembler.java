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

import vip.mate.system.cms.domain.model.entity.CmsNav;
import vip.mate.system.cms.infrastructure.dao.po.CmsNavPO;

/** 导航 PO &lt;-&gt; 实体转换。 */
public final class CmsNavAssembler {

    private CmsNavAssembler() {
    }

    public static CmsNavPO toPO(CmsNav e) {
        CmsNavPO po = new CmsNavPO();
        po.setId(e.getId());
        po.setName(e.getName());
        po.setIcon(e.getIcon());
        po.setUrl(e.getUrl());
        po.setDescription(e.getDescription());
        po.setGroupName(e.getGroupName());
        po.setExternal(e.getExternal());
        po.setSort(e.getSort());
        po.setStatus(e.getStatus());
        return po;
    }

    public static CmsNav toEntity(CmsNavPO po) {
        return CmsNav.builder()
                .id(po.getId())
                .name(po.getName())
                .icon(po.getIcon())
                .url(po.getUrl())
                .description(po.getDescription())
                .groupName(po.getGroupName())
                .external(po.getExternal())
                .sort(po.getSort())
                .status(po.getStatus())
                .createdAt(po.getCreatedAt())
                .updatedAt(po.getUpdatedAt())
                .build();
    }
}
