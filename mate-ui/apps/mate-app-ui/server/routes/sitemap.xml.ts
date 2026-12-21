// 自建 sitemap(不引 @nuxtjs/sitemap, 少一个依赖):
// 公开页静态列出 + 商城商品动态追加; SSR 直连后端, 失败时降级为静态清单。
import { defineEventHandler } from 'h3'

interface SitemapProduct { id: string; updatedAt?: string }

export default defineEventHandler(async (event) => {
  const config = useRuntimeConfig(event)
  const site = String((config.public as Record<string, unknown>).siteUrl || 'http://localhost:3100').replace(/\/$/, '')

  const urls: string[] = [
    `${site}/`,
    `${site}/login`,
    `${site}/register`,
    `${site}/coupons`,
  ]

  try {
    const res = await $fetch<{ success: boolean; data: SitemapProduct[] }>(
      `${config.apiTarget}/api/v1/shop/products`,
      { retry: 0, timeout: 5000 },
    )
    for (const p of res?.data || []) {
      urls.push(`${site}/product/${p.id}`)
    }
  } catch {
    // 后端不可达: 仅输出静态页, 不影响爬虫收录其余地址
  }

  const xml = [
    '<?xml version="1.0" encoding="UTF-8"?>',
    '<urlset xmlns="http://www.sitemaps.org/schemas/sitemap/0.9">',
    ...urls.map(u => `  <url><loc>${u}</loc><changefreq>daily</changefreq><priority>0.7</priority></url>`),
    '</urlset>',
  ].join('\n')

  setHeader(event, 'content-type', 'application/xml; charset=utf-8')
  return xml
})
