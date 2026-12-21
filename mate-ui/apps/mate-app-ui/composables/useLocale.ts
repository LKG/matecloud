// 国际化/语言偏好: cookie 持久化(SSR 可读), 供首页顶部语言按钮与后续多语言使用。
// 当前仅记录并持久化语言偏好, 界面文案翻译随后接入 i18n 后生效。
import { computed } from 'vue'

export type LocaleCode = 'zh-CN' | 'zh-TW' | 'en-US'

export const LOCALE_LABELS: Record<LocaleCode, string> = {
  'zh-CN': '简体中文',
  'zh-TW': '繁體中文',
  'en-US': 'English',
}

export const LOCALE_OPTIONS: { code: LocaleCode; name: string }[] = [
  { code: 'zh-CN', name: '简体中文' },
  { code: 'zh-TW', name: '繁體中文' },
  { code: 'en-US', name: 'English' },
]

export function useLocale() {
  const code = useCookie<LocaleCode>('mate_locale', {
    maxAge: 60 * 60 * 24 * 365,
    sameSite: 'lax',
    path: '/',
    default: () => 'zh-CN' as LocaleCode,
  })

  const locale = computed<LocaleCode>(() => code.value || 'zh-CN')
  const label = computed(() => LOCALE_LABELS[locale.value])

  function setLocale(c: LocaleCode) {
    code.value = c
  }

  return { locale, label, setLocale }
}
