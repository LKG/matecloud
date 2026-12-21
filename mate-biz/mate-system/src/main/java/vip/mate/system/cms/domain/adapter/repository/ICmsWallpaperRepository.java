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
package vip.mate.system.cms.domain.adapter.repository;

import vip.mate.system.cms.domain.model.entity.CmsWallpaper;

import java.util.List;

/** 壁纸仓储。 */
public interface ICmsWallpaperRepository {
    void save(CmsWallpaper wallpaper);
    void update(CmsWallpaper wallpaper);
    void deleteById(String id);
    CmsWallpaper findById(String id);
    /** 全部(后台管理列表), 按 sort 升序。 */
    List<CmsWallpaper> listAll();
    /** 仅启用(status=1), 按 sort 升序(C 端)。 */
    List<CmsWallpaper> listEnabled();
}
