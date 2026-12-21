// 全局 i18n 副作用: 让 <html lang> 跟随 mate_locale 语言偏好(响应式), 供 SEO/无障碍/字体回退。
export default defineNuxtPlugin(() => {
  const { locale } = useLocale()
  useHead({ htmlAttrs: { lang: locale } })
})
