import { client } from '../client'
import type { Result } from '../../types/result'
import type {
  CmsWallpaper, CmsNav, CmsWallpaperCommand, CmsNavCommand,
} from '../../types/cms'

// Re-export domain types so views can import everything from one module.
export type {
  CmsWallpaper, CmsNav, CmsWallpaperCommand, CmsNavCommand,
} from '../../types/cms'

// ── C 端公开只读 /cms (匿名, 仅 status=1) ─────────────────────────────────────
export const cmsPublicApi = {
  /** 首页壁纸列表。 */
  wallpapers: () => client.get<any, Result<CmsWallpaper[]>>('/cms/wallpapers'),
  /** 首页导航宫格列表。 */
  navs: () => client.get<any, Result<CmsNav[]>>('/cms/navs'),
}

// ── 后台管理 /cms/admin (admin 会话 + cms:* 权限) ─────────────────────────────
export const cmsAdminApi = {
  // 壁纸
  listWallpapers: () => client.get<any, Result<CmsWallpaper[]>>('/cms/admin/wallpapers'),
  createWallpaper: (data: CmsWallpaperCommand) => client.post<any, Result<string>>('/cms/admin/wallpapers', data),
  updateWallpaper: (id: string, data: CmsWallpaperCommand) => client.put<any, Result<void>>(`/cms/admin/wallpapers/${id}`, data),
  deleteWallpaper: (id: string) => client.delete<any, Result<void>>(`/cms/admin/wallpapers/${id}`),

  // 导航
  listNavs: () => client.get<any, Result<CmsNav[]>>('/cms/admin/navs'),
  createNav: (data: CmsNavCommand) => client.post<any, Result<string>>('/cms/admin/navs', data),
  updateNav: (id: string, data: CmsNavCommand) => client.put<any, Result<void>>(`/cms/admin/navs/${id}`, data),
  deleteNav: (id: string) => client.delete<any, Result<void>>(`/cms/admin/navs/${id}`),
}

/** Aggregated CMS API namespace. */
export const cmsApi = {
  public: cmsPublicApi,
  admin: cmsAdminApi,
}
