// 轻量国际化(i18n): 无第三方依赖, 语言偏好复用 useLocale 的 mate_locale cookie(SSR 可读)。
// 提供响应式 t(key, params?) 与 locale/setLocale; 词条按 LocaleCode 分字典, 缺失回落 zh-CN 再回落 key。
// 仅覆盖前端 UI 文案(外壳/首页/抽屉/通用); 后端数据(如 CMS 导航名)由服务端 i18n 负责, 不在此列。
import { computed } from 'vue'
import { useLocale, type LocaleCode } from './useLocale'

type Messages = Record<string, string>

const zhCN: Messages = {
  'brand.name': '公文库',
  'home.subtitle': '一站式文档 · AI · 会员服务',
  'topbar.customize': '自定义',
  'topbar.settings': '设置',
  'topbar.me': '我的',
  'topbar.toDark': '切到暗黑',
  'topbar.toLight': '切到浅色',
  'topbar.language': '语言 / Language',
  'home.navFallbackGroup': '导航',
  'home.emptyNav': '首页导航尚未配置',
  'lang.savedToast': '语言偏好已保存，界面多语言即将上线',
  'customize.title': '自定义首页',
  'customize.wallpaperSection': '选择壁纸',
  'customize.default': '默认',
  'customize.navSection': '首页导航显示',
  'customize.noWallpaper': '后台暂未配置壁纸',
  'customize.noNav': '后台暂未配置导航',
  'settings.title': '设置',
  'settings.themeColor': '主题色',
  'settings.themeColorValue': '经典蓝',
  'settings.clearLocal': '清除本地个性化',
  'settings.soonToast': '该选项即将开放, 敬请期待',
  'settings.clearedToast': '已清除本地壁纸与导航设置',
  'common.cancel': '取消',
}

const zhTW: Messages = {
  'brand.name': '公文庫',
  'home.subtitle': '一站式文件 · AI · 會員服務',
  'topbar.customize': '自訂',
  'topbar.settings': '設定',
  'topbar.me': '我的',
  'topbar.toDark': '切到深色',
  'topbar.toLight': '切到淺色',
  'topbar.language': '語言 / Language',
  'home.navFallbackGroup': '導覽',
  'home.emptyNav': '首頁導覽尚未配置',
  'lang.savedToast': '語言偏好已儲存，介面多語言即將上線',
  'customize.title': '自訂首頁',
  'customize.wallpaperSection': '選擇桌布',
  'customize.default': '預設',
  'customize.navSection': '首頁導覽顯示',
  'customize.noWallpaper': '後台暫未配置桌布',
  'customize.noNav': '後台暫未配置導覽',
  'settings.title': '設定',
  'settings.themeColor': '主題色',
  'settings.themeColorValue': '經典藍',
  'settings.clearLocal': '清除本機個人化',
  'settings.soonToast': '該選項即將開放，敬請期待',
  'settings.clearedToast': '已清除本機桌布與導覽設定',
  'common.cancel': '取消',
}

const enUS: Messages = {
  'brand.name': 'DocuBase',
  'home.subtitle': 'Documents · AI · Membership, all in one',
  'topbar.customize': 'Customize',
  'topbar.settings': 'Settings',
  'topbar.me': 'Profile',
  'topbar.toDark': 'Switch to dark',
  'topbar.toLight': 'Switch to light',
  'topbar.language': 'Language / 语言',
  'home.navFallbackGroup': 'Shortcuts',
  'home.emptyNav': 'No home navigation configured yet',
  'lang.savedToast': 'Language preference saved. Full UI translation is coming soon.',
  'customize.title': 'Customize Home',
  'customize.wallpaperSection': 'Choose Wallpaper',
  'customize.default': 'Default',
  'customize.navSection': 'Home Navigation',
  'customize.noWallpaper': 'No wallpapers configured yet',
  'customize.noNav': 'No navigation configured yet',
  'settings.title': 'Settings',
  'settings.themeColor': 'Theme Color',
  'settings.themeColorValue': 'Classic Blue',
  'settings.clearLocal': 'Clear Local Preferences',
  'settings.soonToast': 'This option is coming soon, stay tuned',
  'settings.clearedToast': 'Local wallpaper & navigation settings cleared',
  'common.cancel': 'Cancel',
}

const DICT: Record<LocaleCode, Messages> = {
  'zh-CN': zhCN,
  'zh-TW': zhTW,
  'en-US': enUS,
}

export function useI18n() {
  const { locale, setLocale } = useLocale()
  const messages = computed<Messages>(() => DICT[locale.value] || zhCN)

  function t(key: string, params?: Record<string, string | number>): string {
    let s = messages.value[key] ?? zhCN[key] ?? key
    if (params) {
      for (const [k, v] of Object.entries(params)) {
        s = s.replace(new RegExp(`\\{${k}\\}`, 'g'), String(v))
      }
    }
    return s
  }

  return { locale, setLocale, t }
}
