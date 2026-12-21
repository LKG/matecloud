// CMS (mate-system cms 上下文): 首页壁纸 + 首页导航宫格

/** 首页壁纸(mate_cms_wallpaper)。 */
export interface CmsWallpaper {
  id: string
  name: string
  url: string
  category?: string | null
  sort: number
  /** 1=启用 0=停用 */
  status: number
  remark?: string | null
  createdAt?: string
  updatedAt?: string
}

/** 首页导航(mate_cms_nav)。 */
export interface CmsNav {
  id: string
  name: string
  /** emoji 或图片URL */
  icon?: string | null
  url: string
  description?: string | null
  /** 分组卡片名 */
  groupName?: string | null
  /** 0=内部路由 1=外链 */
  external: number
  sort: number
  /** 1=启用 0=停用 */
  status: number
  createdAt?: string
  updatedAt?: string
}

/** 壁纸新增/编辑命令。 */
export interface CmsWallpaperCommand {
  name: string
  url: string
  category?: string | null
  sort?: number | null
  status?: number | null
  remark?: string | null
}

/** 导航新增/编辑命令。 */
export interface CmsNavCommand {
  name: string
  icon?: string | null
  url: string
  description?: string | null
  groupName?: string | null
  external?: number | null
  sort?: number | null
  status?: number | null
}
