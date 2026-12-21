<template>
  <div class="page">
    <van-nav-bar title="基础信息" left-arrow @click-left="router.back()" />

    <van-loading v-if="loading" class="load-center" />
    <template v-else>
      <div class="card">
        <van-form @submit="saveProfile">
          <van-cell-group inset>
            <van-field v-model="profile.nickname" label="昵称" placeholder="昵称" />
            <van-field v-model="profile.email" label="邮箱" placeholder="用于账号找回" type="email" />
            <van-field v-model="profile.qq" label="QQ" placeholder="选填" />
            <van-field v-model="profile.birthday" label="生日" placeholder="YYYY-MM-DD" />
            <van-field v-model="profile.avatar" label="头像" placeholder="头像 URL" />
          </van-cell-group>
          <div class="blk-btn"><van-button block round color="#1677ff" native-type="submit" :loading="saving">保存资料</van-button></div>
        </van-form>
      </div>
    </template>
  </div>
</template>

<script setup lang="ts">
// 个人中心收敛子页: 基础信息编辑(原 user.vue 内联表单迁出)。
import { reactive, ref } from 'vue'
import { showToast } from 'vant'

definePageMeta({ middleware: ['member-auth'] })
useSeoMeta({ title: '基础信息 | 公文库', robots: 'noindex' })

const router = useRouter()
const api = useApi()

const loading = ref(true)
const saving = ref(false)
const profile = reactive({ nickname: '', email: '', qq: '', birthday: '', avatar: '' })

async function load() {
  loading.value = true
  try {
    const m = await api.memberInfo()
    profile.nickname = m.nickname || ''
    profile.email = m.email || ''
    profile.qq = m.qq || ''
    profile.birthday = m.birthday || ''
    profile.avatar = m.avatar || ''
  } catch (e: any) { showToast(e?.message || '加载失败') }
  finally { loading.value = false }
}
onMounted(load)

async function saveProfile() {
  saving.value = true
  try {
    await api.memberUpdateProfile({ ...profile })
    showToast('资料已更新')
    router.back()
  } catch (e: any) { showToast(e?.message || '保存失败') }
  finally { saving.value = false }
}
</script>

<style scoped>
.load-center { display: flex; justify-content: center; padding: 40px 0; }
.blk-btn { margin: 14px 14px 4px; }
</style>
