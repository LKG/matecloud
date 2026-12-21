<template>
  <van-popup
    :show="show"
    position="bottom"
    round
    closeable
    @update:show="(v: boolean) => emit('update:show', v)"
  >
    <div class="st-body">
      <div class="st-title">设置</div>
      <van-cell-group inset class="st-group">
        <van-cell title="主题色" is-link value="经典蓝" @click="soon" />
        <van-cell title="清除本地个性化" is-link @click="clearLocal" />
      </van-cell-group>
    </div>
  </van-popup>
</template>

<script setup lang="ts">
import { showToast } from 'vant'

defineProps<{ show: boolean }>()
const emit = defineEmits<{ (e: 'update:show', v: boolean): void }>()

function soon() {
  showToast('该选项即将开放, 敬请期待')
}
function clearLocal() {
  if (import.meta.client) {
    localStorage.removeItem('mate_home_wallpaper')
    localStorage.removeItem('mate_home_hidden_navs')
  }
  showToast('已清除本地壁纸与导航设置')
}
</script>

<style scoped>
.st-body { padding: 20px 4px 28px; }
.st-title { font-size: 17px; font-weight: 700; color: var(--app-ink); padding: 0 16px 6px; }
.st-group { --van-cell-group-inset-padding: 0 12px; }
</style>
