<template>
  <van-popup
    :show="show"
    position="bottom"
    round
    closeable
    @update:show="(v: boolean) => emit('update:show', v)"
  >
    <div class="st-body">
      <div class="st-title">{{ t('settings.title') }}</div>
      <van-cell-group inset class="st-group">
        <van-cell :title="t('settings.themeColor')" is-link :value="t('settings.themeColorValue')" @click="soon" />
        <van-cell :title="t('settings.clearLocal')" is-link @click="clearLocal" />
      </van-cell-group>
    </div>
  </van-popup>
</template>

<script setup lang="ts">
import { showToast } from 'vant'

defineProps<{ show: boolean }>()
const emit = defineEmits<{ (e: 'update:show', v: boolean): void }>()

const { t } = useI18n()

function soon() {
  showToast(t('settings.soonToast'))
}
function clearLocal() {
  if (import.meta.client) {
    localStorage.removeItem('mate_home_wallpaper')
    localStorage.removeItem('mate_home_hidden_navs')
  }
  showToast(t('settings.clearedToast'))
}
</script>

<style scoped>
.st-body { padding: 20px 4px 28px; }
.st-title { font-size: 17px; font-weight: 700; color: var(--app-ink); padding: 0 16px 6px; }
.st-group { --van-cell-group-inset-padding: 0 12px; }
</style>
