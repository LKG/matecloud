<template>
  <div class="home">
    <!-- 选中壁纸层(仅客户端选定后渲染, 无则回退 body 渐变) -->
    <div v-if="wallpaperUrl" class="home-wallpaper" :style="{ backgroundImage: `url(${wallpaperUrl})` }" />

    <!-- 顶部控件: 左自定义 / 右 暗黑·语言·设置·我的 (紧凑贴边) -->
    <div class="home-topbar">
      <button class="hb-pill" @click="customizeOpen = true">
        <van-icon name="apps-o" />
        <span>{{ t('topbar.customize') }}</span>
      </button>
      <div class="hb-right">
        <button class="hb-ico" :title="isDark ? t('topbar.toLight') : t('topbar.toDark')" @click="toggleDark">
          <span class="hb-glyph">{{ isDark ? '☀️' : '🌙' }}</span>
        </button>
        <button class="hb-ico" :title="t('topbar.language')" @click="langOpen = true">
          <span class="hb-glyph hb-lang">文<small>A</small></span>
        </button>
        <button class="hb-ico" :title="t('topbar.settings')" @click="settingsOpen = true">
          <van-icon name="setting-o" />
        </button>
        <button class="hb-ico" :title="t('topbar.me')" @click="navigateTo('/user')">
          <van-icon name="user-o" />
        </button>
      </div>
    </div>

    <!-- 品牌标题 -->
    <div class="home-hero">
      <div class="hh-title">{{ t('brand.name') }}</div>
      <div class="hh-sub">{{ t('home.subtitle') }}</div>
    </div>

    <!-- 导航宫格(按分组卡片) -->
    <div v-for="g in groups" :key="g.name" class="card nav-group">
      <div class="ng-title">{{ g.name }}</div>
      <div class="ng-grid">
        <div v-for="n in g.items" :key="n.id" class="ng-cell" @click="openNav(n)">
          <span class="ng-icon">
            <img v-if="isImg(n.icon)" :src="n.icon!" alt="" />
            <template v-else>{{ n.icon || '🔗' }}</template>
          </span>
          <span class="ng-name">{{ n.name }}</span>
        </div>
      </div>
    </div>
    <div v-if="!pending && !groups.length" class="empty-tip">{{ t('home.emptyNav') }}</div>

    <CustomizeSheet
      v-model:show="customizeOpen"
      :wallpapers="wallpapers || []"
      :navs="navs || []"
      :current-wallpaper-id="selectedWallpaperId"
      :hidden-nav-ids="hiddenNavIds"
      @pick-wallpaper="pickWallpaper"
      @toggle-nav="toggleNav"
    />
    <SettingsSheet v-model:show="settingsOpen" />
    <van-action-sheet
      v-model:show="langOpen"
      :actions="langActions"
      :cancel-text="t('common.cancel')"
      close-on-click-action
      @select="onPickLang"
    />
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, onMounted } from 'vue'
import { navigateTo } from '#app'
import { showToast } from 'vant'
import type { CmsNav, CmsWallpaper } from '@matecloud/core'
import { LOCALE_OPTIONS, type LocaleCode } from '~/composables/useLocale'
import CustomizeSheet from '~/components/CustomizeSheet.vue'
import SettingsSheet from '~/components/SettingsSheet.vue'

const API = useApi()
const { isDark, toggle: toggleDark } = useTheme()
const { locale, setLocale, t } = useI18n()

// SSR 取公开壁纸 + 导航, 首屏即可宫格化, 利于 SEO
const { data: wallpapers, pending } = await useAsyncData('cms-wallpapers', () => API.cmsWallpapers().catch(() => [] as CmsWallpaper[]))
const { data: navs } = await useAsyncData('cms-navs', () => API.cmsNavs().catch(() => [] as CmsNav[]))

useSeoMeta({
  title: '公文库 - 文档 · AI · 会员服务',
  description: '公文库首页：自定义壁纸与导航宫格，直达挂历、商城、会员、订单等服务。',
  ogTitle: '公文库',
  ogDescription: '一站式文档 · AI · 会员服务',
})

function isImg(icon?: string | null): boolean {
  return !!icon && /^(https?:)?\/\//.test(icon)
}

// ---- 本地个性化(壁纸选择 + 导航显隐), localStorage 持久化 ----
const WP_KEY = 'mate_home_wallpaper'
const HIDDEN_KEY = 'mate_home_hidden_navs'
const selectedWallpaperId = ref('')
const hiddenNavIds = ref<string[]>([])
const customizeOpen = ref(false)
const settingsOpen = ref(false)
const langOpen = ref(false)
const langActions = computed(() => LOCALE_OPTIONS.map((o) => ({ name: o.name + (o.code === locale.value ? ' ✓' : '') })))
function onPickLang(_action: unknown, index: number) {
  const code = LOCALE_OPTIONS[index]?.code as LocaleCode | undefined
  if (!code) return
  setLocale(code)
  showToast(t('lang.savedToast'))
}

onMounted(() => {
  try {
    selectedWallpaperId.value = localStorage.getItem(WP_KEY) || ''
    hiddenNavIds.value = JSON.parse(localStorage.getItem(HIDDEN_KEY) || '[]')
  } catch { /* 本地存储异常忽略 */ }
})

const wallpaperUrl = computed(() => {
  const hit = (wallpapers.value || []).find((w) => w.id === selectedWallpaperId.value)
  return hit?.url || ''
})

const groups = computed(() => {
  const visible = (navs.value || []).filter((n) => !hiddenNavIds.value.includes(n.id))
  const map = new Map<string, CmsNav[]>()
  for (const n of visible) {
    const key = n.groupName || t('home.navFallbackGroup')
    if (!map.has(key)) map.set(key, [])
    map.get(key)!.push(n)
  }
  return Array.from(map, ([name, items]) => ({ name, items }))
})

function pickWallpaper(id: string) {
  selectedWallpaperId.value = id
  if (import.meta.client) localStorage.setItem(WP_KEY, id)
}
function toggleNav(id: string) {
  const set = new Set(hiddenNavIds.value)
  set.has(id) ? set.delete(id) : set.add(id)
  hiddenNavIds.value = Array.from(set)
  if (import.meta.client) localStorage.setItem(HIDDEN_KEY, JSON.stringify(hiddenNavIds.value))
}

function openNav(n: CmsNav) {
  if (n.external === 1) {
    if (import.meta.client) window.open(n.url, '_blank', 'noopener')
  } else {
    navigateTo(n.url)
  }
}

// 暗黑切换时, 首页根容器 class 供样式微调(占位, 令牌已全局覆写)
watch(isDark, () => {})
</script>

<style scoped>
.home { min-height: 100vh; padding: 10px 10px 28px; max-width: 760px; margin: 0 auto; }
.home-topbar { display: flex; align-items: center; justify-content: space-between; }
.hb-pill {
  display: inline-flex; align-items: center; gap: 4px; cursor: pointer;
  background: var(--app-glass); color: var(--app-ink); border-radius: 999px; padding: 5px 11px;
  font-size: 12px; border: 1px solid var(--app-border); backdrop-filter: blur(20px); -webkit-backdrop-filter: blur(20px);
}
.hb-pill .van-icon { font-size: 14px; }
.hb-right { display: flex; align-items: center; gap: 6px; }
.hb-ico {
  width: 30px; height: 30px; border-radius: 50%; border: 1px solid var(--app-border); cursor: pointer;
  background: var(--app-glass); color: var(--app-ink); display: flex; align-items: center; justify-content: center;
  font-size: 16px; padding: 0; backdrop-filter: blur(20px); -webkit-backdrop-filter: blur(20px);
}
.hb-glyph { font-size: 15px; line-height: 1; }
.hb-lang { font-weight: 700; letter-spacing: -1px; }
.hb-lang small { font-size: 10px; margin-left: 1px; }
.home-hero { text-align: center; margin: 26px 0 8px; }
.hh-title { font-size: 30px; font-weight: 800; letter-spacing: 3px; color: var(--app-ink); }
.hh-sub { font-size: 13px; color: var(--app-ink-60); margin-top: 6px; }
.nav-group { margin-top: 14px; }
.ng-title { font-size: 14px; font-weight: 600; color: var(--app-ink); margin-bottom: 12px; }
.ng-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 14px 8px; }
.ng-cell { display: flex; flex-direction: column; align-items: center; gap: 6px; cursor: pointer; -webkit-tap-highlight-color: transparent; }
.ng-icon {
  width: 52px; height: 52px; border-radius: 14px; display: flex; align-items: center; justify-content: center;
  font-size: 26px; background: var(--app-glass); border: 1px solid var(--app-border);
}
.ng-icon img { width: 30px; height: 30px; border-radius: 8px; object-fit: cover; }
.ng-name { font-size: 12px; color: var(--app-ink-60); text-align: center; }
</style>
