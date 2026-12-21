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

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import vip.mate.base.result.Result;
import vip.mate.system.cms.application.CmsQueryService;
import vip.mate.system.cms.domain.model.entity.CmsNav;
import vip.mate.system.cms.domain.model.entity.CmsWallpaper;

import java.util.List;

/**
 * CMS 公共只读入口 —— 会员端新首页匿名读取壁纸与导航宫格。
 *
 * <p>{@code /api/v1/cms/wallpapers}、{@code /api/v1/cms/navs} 已加入
 * MonolithSecurityConfig 放行清单(精确匹配), 仅返回 status=1 且按 sort 排序的结果。
 *
 * @author mateaix
 */
@RestController
@RequestMapping("/api/v1/cms")
@RequiredArgsConstructor
public class CmsPublicController {

    private final CmsQueryService queryService;

    /** 启用壁纸列表(C 端首页自定义壁纸宫格)。 */
    @GetMapping("/wallpapers")
    public Result<List<CmsWallpaper>> wallpapers() {
        return Result.ok(queryService.listEnabledWallpapers());
    }

    /** 启用导航列表(C 端首页宫格)。 */
    @GetMapping("/navs")
    public Result<List<CmsNav>> navs() {
        return Result.ok(queryService.listEnabledNavs());
    }
}
