// 全局暗黑模式: cookie 持久化(SSR 可读, 配合 nuxt.config 内联脚本防 FOUC),
// 切换时在 <html> 上加/去 `van-theme-dark`(Vant 4 自动暗色) 与 `data-theme="dark"`
// (main.css 深色令牌覆写)。语言/主题色为占位, 后续扩展。
import { computed } from 'vue'

export type ThemeMode = 'light' | 'dark'

export function useTheme() {
  const mode = useCookie<ThemeMode>('mate_theme', {
    maxAge: 60 * 60 * 24 * 365,
    sameSite: 'lax',
    path: '/',
    default: () => 'light' as ThemeMode,
  })

  const isDark = computed(() => mode.value === 'dark')

  function apply() {
    if (import.meta.server) return
    const el = document.documentElement
    el.classList.toggle('van-theme-dark', isDark.value)
    el.setAttribute('data-theme', isDark.value ? 'dark' : 'light')
  }

  function setDark(v: boolean) {
    mode.value = v ? 'dark' : 'light'
    apply()
  }

  function toggle() {
    setDark(!isDark.value)
  }

  // 首屏(含水合后)确保 DOM 与 cookie 一致
  if (import.meta.client) apply()

  return { mode, isDark, setDark, toggle }
}
