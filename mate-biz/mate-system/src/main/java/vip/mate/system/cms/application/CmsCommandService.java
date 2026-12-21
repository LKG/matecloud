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
package vip.mate.system.cms.application;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vip.mate.base.exception.BizException;
import vip.mate.system.cms.domain.adapter.repository.ICmsNavRepository;
import vip.mate.system.cms.domain.adapter.repository.ICmsWallpaperRepository;
import vip.mate.system.cms.domain.model.entity.CmsNav;
import vip.mate.system.cms.domain.model.entity.CmsWallpaper;
import vip.mate.system.cms.types.exception.CmsErrorCode;

/** CMS 壁纸/导航写操作。 */
@Service
@RequiredArgsConstructor
public class CmsCommandService {

    private final ICmsWallpaperRepository wallpaperRepository;
    private final ICmsNavRepository navRepository;

    /** 壁纸新增/编辑命令。 */
    public record WallpaperCommand(String name, String url, String category,
                                   Integer sort, Integer status, String remark) {}

    /** 导航新增/编辑命令。 */
    public record NavCommand(String name, String icon, String url, String description,
                             String groupName, Integer external, Integer sort, Integer status) {}

    @Transactional
    public String createWallpaper(WallpaperCommand cmd) {
        CmsWallpaper wallpaper = CmsWallpaper.create(cmd.name(), cmd.url(), cmd.category(),
                cmd.sort(), cmd.status(), cmd.remark());
        wallpaperRepository.save(wallpaper);
        return wallpaper.getId();
    }

    @Transactional
    public void updateWallpaper(String id, WallpaperCommand cmd) {
        CmsWallpaper existing = wallpaperRepository.findById(id);
        if (existing == null) throw BizException.of(CmsErrorCode.WALLPAPER_NOT_EXIST);
        existing.setName(cmd.name());
        existing.setUrl(cmd.url());
        existing.setCategory(cmd.category());
        existing.setSort(cmd.sort() == null ? 0 : cmd.sort());
        existing.setStatus(cmd.status() == null ? 1 : cmd.status());
        existing.setRemark(cmd.remark());
        wallpaperRepository.update(existing);
    }

    @Transactional
    public void deleteWallpaper(String id) {
        if (wallpaperRepository.findById(id) == null) throw BizException.of(CmsErrorCode.WALLPAPER_NOT_EXIST);
        wallpaperRepository.deleteById(id);
    }

    @Transactional
    public String createNav(NavCommand cmd) {
        CmsNav nav = CmsNav.create(cmd.name(), cmd.icon(), cmd.url(), cmd.description(),
                cmd.groupName(), cmd.external(), cmd.sort(), cmd.status());
        navRepository.save(nav);
        return nav.getId();
    }

    @Transactional
    public void updateNav(String id, NavCommand cmd) {
        CmsNav existing = navRepository.findById(id);
        if (existing == null) throw BizException.of(CmsErrorCode.NAV_NOT_EXIST);
        existing.setName(cmd.name());
        existing.setIcon(cmd.icon());
        existing.setUrl(cmd.url());
        existing.setDescription(cmd.description());
        existing.setGroupName(cmd.groupName());
        existing.setExternal(cmd.external() == null ? 0 : cmd.external());
        existing.setSort(cmd.sort() == null ? 0 : cmd.sort());
        existing.setStatus(cmd.status() == null ? 1 : cmd.status());
        navRepository.update(existing);
    }

    @Transactional
    public void deleteNav(String id) {
        if (navRepository.findById(id) == null) throw BizException.of(CmsErrorCode.NAV_NOT_EXIST);
        navRepository.deleteById(id);
    }
}
