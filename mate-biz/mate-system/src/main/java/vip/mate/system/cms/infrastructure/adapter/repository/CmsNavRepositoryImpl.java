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

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import vip.mate.system.cms.domain.adapter.repository.ICmsNavRepository;
import vip.mate.system.cms.domain.model.entity.CmsNav;
import vip.mate.system.cms.infrastructure.dao.CmsNavDao;
import vip.mate.system.cms.infrastructure.dao.po.CmsNavPO;

import java.util.List;

/** 导航仓储实现: PO&lt;-&gt;实体转换 + 按 sort 升序; save 回填雪花 id。 */
@Repository
@RequiredArgsConstructor
public class CmsNavRepositoryImpl implements ICmsNavRepository {

    private final CmsNavDao cmsNavDao;

    @Override
    public void save(CmsNav nav) {
        CmsNavPO po = CmsNavAssembler.toPO(nav);
        cmsNavDao.insert(po);
        nav.setId(po.getId());
    }

    @Override
    public void update(CmsNav nav) {
        cmsNavDao.updateById(CmsNavAssembler.toPO(nav));
    }

    @Override
    public void deleteById(String id) {
        cmsNavDao.deleteById(id);
    }

    @Override
    public CmsNav findById(String id) {
        CmsNavPO po = cmsNavDao.selectById(id);
        return po == null ? null : CmsNavAssembler.toEntity(po);
    }

    @Override
    public List<CmsNav> listAll() {
        return cmsNavDao.selectList(new LambdaQueryWrapper<CmsNavPO>()
                        .orderByAsc(CmsNavPO::getSort)
                        .orderByDesc(CmsNavPO::getCreatedAt))
                .stream().map(CmsNavAssembler::toEntity).toList();
    }

    @Override
    public List<CmsNav> listEnabled() {
        return cmsNavDao.selectList(new LambdaQueryWrapper<CmsNavPO>()
                        .eq(CmsNavPO::getStatus, 1)
                        .orderByAsc(CmsNavPO::getSort)
                        .orderByDesc(CmsNavPO::getCreatedAt))
                .stream().map(CmsNavAssembler::toEntity).toList();
    }
}
