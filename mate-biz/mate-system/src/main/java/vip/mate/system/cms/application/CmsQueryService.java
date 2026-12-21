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
import vip.mate.system.cms.domain.adapter.repository.ICmsNavRepository;
import vip.mate.system.cms.domain.adapter.repository.ICmsWallpaperRepository;
import vip.mate.system.cms.domain.model.entity.CmsNav;
import vip.mate.system.cms.domain.model.entity.CmsWallpaper;

import java.util.List;

/** CMS 壁纸/导航读操作。 */
@Service
@RequiredArgsConstructor
public class CmsQueryService {

    private final ICmsWallpaperRepository wallpaperRepository;
    private final ICmsNavRepository navRepository;

    /** 后台: 全部壁纸(含停用)。 */
    public List<CmsWallpaper> listAllWallpapers() {
        return wallpaperRepository.listAll();
    }

    /** C 端: 仅启用壁纸。 */
    public List<CmsWallpaper> listEnabledWallpapers() {
        return wallpaperRepository.listEnabled();
    }

    /** 后台: 全部导航(含停用)。 */
    public List<CmsNav> listAllNavs() {
        return navRepository.listAll();
    }

    /** C 端: 仅启用导航。 */
    public List<CmsNav> listEnabledNavs() {
        return navRepository.listEnabled();
    }
}
