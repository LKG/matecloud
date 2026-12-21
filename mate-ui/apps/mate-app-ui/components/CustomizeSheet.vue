<template>
  <van-popup
    :show="show"
    position="bottom"
    round
    closeable
    :style="{ maxHeight: '76vh' }"
    @update:show="(v: boolean) => emit('update:show', v)"
  >
    <div class="cz-body">
      <div class="cz-title">{{ t('customize.title') }}</div>

      <!-- 壁纸宫格 -->
      <div class="cz-sec">
        <div class="cz-sec-head">{{ t('customize.wallpaperSection') }}</div>
        <div class="cz-wp-grid">
          <div
            class="cz-wp-cell cz-wp-default"
            :class="{ 'cz-wp-active': !currentWallpaperId }"
            @click="emit('pick-wallpaper', '')"
          >
            <span class="cz-wp-default-label">{{ t('customize.default') }}</span>
          </div>
          <div
            v-for="w in wallpapers"
            :key="w.id"
            class="cz-wp-cell"
            :class="{ 'cz-wp-active': w.id === currentWallpaperId }"
            :style="{ backgroundImage: `url(${w.url})` }"
            @click="emit('pick-wallpaper', w.id)"
          >
            <span class="cz-wp-name">{{ w.name }}</span>
          </div>
        </div>
        <div v-if="!wallpapers.length" class="cz-empty">{{ t('customize.noWallpaper') }}</div>
      </div>

      <!-- 首页导航显隐 -->
      <div class="cz-sec">
        <div class="cz-sec-head">{{ t('customize.navSection') }}</div>
        <div v-for="g in groupedNavs" :key="g.name" class="cz-nav-group">
          <div class="cz-nav-group-name">{{ g.name }}</div>
          <div class="cz-nav-row">
            <van-switch
              v-for="n in g.items"
              :key="n.id"
              :model-value="!hiddenNavIds.includes(n.id)"
              size="20px"
              @update:model-value="() => emit('toggle-nav', n.id)"
            >
              <template #active-color>#1677ff</template>
            </van-switch>
          </div>
          <div class="cz-nav-names">
            <span v-for="n in g.items" :key="n.id">{{ n.name }}</span>
          </div>
        </div>
        <div v-if="!navs.length" class="cz-empty">{{ t('customize.noNav') }}</div>
      </div>
    </div>
  </van-popup>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import type { CmsNav, CmsWallpaper } from '@matecloud/core'

const { t } = useI18n()

const props = defineProps<{
  show: boolean
  wallpapers: CmsWallpaper[]
  navs: CmsNav[]
  currentWallpaperId: string
  hiddenNavIds: string[]
}>()

const emit = defineEmits<{
  (e: 'update:show', v: boolean): void
  (e: 'pick-wallpaper', id: string): void
  (e: 'toggle-nav', id: string): void
}>()

const groupedNavs = computed(() => {
  const map = new Map<string, CmsNav[]>()
  for (const n of props.navs) {
    const key = n.groupName || t('home.navFallbackGroup')
    if (!map.has(key)) map.set(key, [])
    map.get(key)!.push(n)
  }
  return Array.from(map, ([name, items]) => ({ name, items }))
})
</script>

<style scoped>
.cz-body { padding: 20px 16px 28px; }
.cz-title { font-size: 17px; font-weight: 700; color: var(--app-ink); margin-bottom: 6px; }
.cz-sec { margin-top: 16px; }
.cz-sec-head { font-size: 13px; color: var(--app-ink-60); margin-bottom: 10px; }
.cz-wp-grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 10px; }
.cz-wp-cell {
  position: relative; aspect-ratio: 9 / 16; border-radius: 10px; background-size: cover; background-position: center;
  border: 2px solid transparent; overflow: hidden; cursor: pointer;
}
.cz-wp-active { border-color: #1677ff; box-shadow: 0 0 0 2px rgba(22, 119, 255, 0.25); }
.cz-wp-name {
  position: absolute; left: 0; right: 0; bottom: 0; padding: 2px 4px; font-size: 10px; color: #fff;
  background: rgba(0, 0, 0, 0.4); text-align: center; white-space: nowrap; overflow: hidden; text-overflow: ellipsis;
}
.cz-wp-default { background: linear-gradient(160deg, #eaf2fe, #d3e0f7); display: flex; align-items: center; justify-content: center; }
.cz-wp-default-label { font-size: 12px; color: var(--app-ink-60); }
.cz-nav-group { margin-bottom: 14px; }
.cz-nav-group-name { font-size: 12px; color: var(--app-ink-40); margin-bottom: 6px; }
.cz-nav-row { display: flex; flex-wrap: wrap; gap: 18px; }
.cz-nav-names { display: flex; flex-wrap: wrap; gap: 18px; margin-top: 4px; }
.cz-nav-names span { font-size: 11px; color: var(--app-ink-60); min-width: 44px; text-align: center; }
.cz-empty { font-size: 12px; color: var(--app-ink-40); padding: 8px 0; }
</style>
