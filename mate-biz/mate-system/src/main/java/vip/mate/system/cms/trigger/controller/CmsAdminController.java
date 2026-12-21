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
package vip.mate.system.cms.trigger.controller;

import cn.dev33.satoken.annotation.SaCheckLogin;
import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import vip.mate.base.result.Result;
import vip.mate.system.admin.trigger.annotation.OperationLog;
import vip.mate.system.cms.application.CmsCommandService;
import vip.mate.system.cms.application.CmsCommandService.NavCommand;
import vip.mate.system.cms.application.CmsCommandService.WallpaperCommand;
import vip.mate.system.cms.application.CmsQueryService;
import vip.mate.system.cms.domain.model.entity.CmsNav;
import vip.mate.system.cms.domain.model.entity.CmsWallpaper;

import java.util.List;

/**
 * CMS 后台管理入口(/api/v1/cms/admin) —— 壁纸与首页导航 CRUD。
 *
 * <p>类级 {@code @SaCheckLogin} + 方法级 {@code @SaCheckPermission}, 权限键对齐
 * menu-manifest.yml 的 {@code cms:*}; 本路径不在 MonolithSecurityConfig 放行清单,
 * 始终走 admin 会话鉴权。
 *
 * @author mateaix
 */
@RestController
@RequestMapping("/api/v1/cms/admin")
@RequiredArgsConstructor
@SaCheckLogin
public class CmsAdminController {

    private final CmsCommandService commandService;
    private final CmsQueryService queryService;

    // ---- 壁纸 ----

    @GetMapping("/wallpapers")
    @SaCheckPermission("cms:wallpaper:list")
    public Result<List<CmsWallpaper>> listWallpapers() {
        return Result.ok(queryService.listAllWallpapers());
    }

    @PostMapping("/wallpapers")
    @SaCheckPermission("cms:wallpaper:add")
    @OperationLog(module = "CMS壁纸", type = "新增")
    public Result<String> createWallpaper(@RequestBody WallpaperCommand command) {
        return Result.ok(commandService.createWallpaper(command));
    }

    @PutMapping("/wallpapers/{id}")
    @SaCheckPermission("cms:wallpaper:edit")
    @OperationLog(module = "CMS壁纸", type = "修改")
    public Result<Void> updateWallpaper(@PathVariable String id, @RequestBody WallpaperCommand command) {
        commandService.updateWallpaper(id, command);
        return Result.ok();
    }

    @DeleteMapping("/wallpapers/{id}")
    @SaCheckPermission("cms:wallpaper:delete")
    @OperationLog(module = "CMS壁纸", type = "删除")
    public Result<Void> deleteWallpaper(@PathVariable String id) {
        commandService.deleteWallpaper(id);
        return Result.ok();
    }

    // ---- 导航 ----

    @GetMapping("/navs")
    @SaCheckPermission("cms:nav:list")
    public Result<List<CmsNav>> listNavs() {
        return Result.ok(queryService.listAllNavs());
    }

    @PostMapping("/navs")
    @SaCheckPermission("cms:nav:add")
    @OperationLog(module = "CMS导航", type = "新增")
    public Result<String> createNav(@RequestBody NavCommand command) {
        return Result.ok(commandService.createNav(command));
    }

    @PutMapping("/navs/{id}")
    @SaCheckPermission("cms:nav:edit")
    @OperationLog(module = "CMS导航", type = "修改")
    public Result<Void> updateNav(@PathVariable String id, @RequestBody NavCommand command) {
        commandService.updateNav(id, command);
        return Result.ok();
    }

    @DeleteMapping("/navs/{id}")
    @SaCheckPermission("cms:nav:delete")
    @OperationLog(module = "CMS导航", type = "删除")
    public Result<Void> deleteNav(@PathVariable String id) {
        commandService.deleteNav(id);
        return Result.ok();
    }
}
