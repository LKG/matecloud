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
import vip.mate.system.cms.domain.adapter.repository.ICmsWallpaperRepository;
import vip.mate.system.cms.domain.model.entity.CmsWallpaper;
import vip.mate.system.cms.infrastructure.dao.CmsWallpaperDao;
import vip.mate.system.cms.infrastructure.dao.po.CmsWallpaperPO;

import java.util.List;

/** 壁纸仓储实现: PO&lt;-&gt;实体转换 + 按 sort 升序; save 回填雪花 id。 */
@Repository
@RequiredArgsConstructor
public class CmsWallpaperRepositoryImpl implements ICmsWallpaperRepository {

    private final CmsWallpaperDao cmsWallpaperDao;

    @Override
    public void save(CmsWallpaper wallpaper) {
        CmsWallpaperPO po = CmsWallpaperAssembler.toPO(wallpaper);
        cmsWallpaperDao.insert(po);
        wallpaper.setId(po.getId());
    }

    @Override
    public void update(CmsWallpaper wallpaper) {
        cmsWallpaperDao.updateById(CmsWallpaperAssembler.toPO(wallpaper));
    }

    @Override
    public void deleteById(String id) {
        cmsWallpaperDao.deleteById(id);
    }

    @Override
    public CmsWallpaper findById(String id) {
        CmsWallpaperPO po = cmsWallpaperDao.selectById(id);
        return po == null ? null : CmsWallpaperAssembler.toEntity(po);
    }

    @Override
    public List<CmsWallpaper> listAll() {
        return cmsWallpaperDao.selectList(new LambdaQueryWrapper<CmsWallpaperPO>()
                        .orderByAsc(CmsWallpaperPO::getSort)
                        .orderByDesc(CmsWallpaperPO::getCreatedAt))
                .stream().map(CmsWallpaperAssembler::toEntity).toList();
    }

    @Override
    public List<CmsWallpaper> listEnabled() {
        return cmsWallpaperDao.selectList(new LambdaQueryWrapper<CmsWallpaperPO>()
                        .eq(CmsWallpaperPO::getStatus, 1)
                        .orderByAsc(CmsWallpaperPO::getSort)
                        .orderByDesc(CmsWallpaperPO::getCreatedAt))
                .stream().map(CmsWallpaperAssembler::toEntity).toList();
    }
}
