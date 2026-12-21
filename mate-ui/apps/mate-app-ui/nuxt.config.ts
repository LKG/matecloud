// 会员端 C 站( mate-app-ui ): Nuxt 3 SSR + Vant 4, SEO 友好, 移动端优先。
// 与后台 apps/admin 完全独立; 会话走 cookie(mate_member_*)以便 SSR 读取。
const apiTarget = process.env.MATE_API_TARGET || 'http://127.0.0.1:9010'

export default defineNuxtConfig({
  // gotab 风改版: Tailwind 工具类(仅此 app 引入, admin 不动) + Vant 组件库
  modules: ['@vant/nuxt', '@nuxtjs/tailwindcss'],
  compatibilityDate: '2026-11-01',
  devServer: { port: 3100 },

  runtimeConfig: {
    // SSR 侧服务端调用后端(不经浏览器)
    apiTarget,
    public: {
      // canonical / sitemap.xml 的站点绝对地址(生产用 NUXT_PUBLIC_SITE_URL 覆盖)
      siteUrl: process.env.NUXT_PUBLIC_SITE_URL || 'http://localhost:3100',
    },
  },

  nitro: {
    // 同源反代网关 /api/v1/**: 浏览器与 SSR 共用, 免 CORS; 生产可换 nginx 转发
    routeRules: {
      '/api/v1/**': { proxy: `${apiTarget}/api/v1/**` },
    },
  },

  app: {
    head: {
      htmlAttrs: { lang: 'zh-CN' },
      meta: [
        { name: 'viewport', content: 'width=device-width, initial-scale=1, viewport-fit=cover' },
        { name: 'theme-color', content: '#1677ff' },
      ],
      // 防 FOUC: 首帧前按 mate_theme cookie 预设 html 暗色 class, 避免浅色闪一下再切黑。
      script: [
        {
          innerHTML:
            "(function(){try{var m=document.cookie.match(/(?:^|; )mate_theme=([^;]*)/);var d=m&&decodeURIComponent(m[1])==='dark';if(d){document.documentElement.classList.add('van-theme-dark');document.documentElement.setAttribute('data-theme','dark');}}catch(e){}})();",
          tagPosition: 'head',
        },
      ],
    },
  },

  css: ['~/assets/css/main.css'],
})
