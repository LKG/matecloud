<template>
  <div class="page">
    <van-nav-bar title="账号信息" left-arrow @click-left="router.back()" />

    <van-loading v-if="loading" class="load-center" />
    <template v-else-if="member">
      <div class="card">
        <van-cell title="手机号" :value="maskMobile(member.mobile)" />
        <van-cell title="注册渠道" :value="member.channel || member.registerSource || '-'" />
        <van-cell title="推荐人" :value="member.referee || '-'" />
        <van-cell title="上次登录" :value="fmtDate(member.lastLoginAt)" />
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
// 个人中心收敛子页: 账号信息只读展示(原 user.vue 底部信息卡迁出, 会员编号不展示)。
import { ref } from 'vue'
import { showToast } from 'vant'
import type { Member } from '@matecloud/core'
import { fmtDate, maskMobile } from '~/utils/fmt'

definePageMeta({ middleware: ['member-auth'] })
useSeoMeta({ title: '账号信息 | 公文库', robots: 'noindex' })

const router = useRouter()
const api = useApi()

const loading = ref(true)
const member = ref<Member | null>(null)

async function load() {
  loading.value = true
  try {
    member.value = await api.memberInfo()
  } catch (e: any) { showToast(e?.message || '加载失败') }
  finally { loading.value = false }
}
onMounted(load)
</script>

<style scoped>
.load-center { display: flex; justify-content: center; padding: 40px 0; }
</style>
