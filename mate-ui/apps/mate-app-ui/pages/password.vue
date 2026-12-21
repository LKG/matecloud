<template>
  <div class="page">
    <van-nav-bar title="修改密码" left-arrow @click-left="router.back()" />

    <div class="card">
      <van-form @submit="savePassword">
        <van-cell-group inset>
          <van-field v-model="pwd.oldPassword" type="password" label="当前密码" />
          <van-field v-model="pwd.newPassword" type="password" label="新密码" placeholder="6-20 位" />
          <van-field v-model="pwd.confirmPassword" type="password" label="确认新密码" />
        </van-cell-group>
        <div class="blk-btn"><van-button block round color="#1677ff" native-type="submit" :loading="savingPwd">修改密码</van-button></div>
      </van-form>
    </div>
  </div>
</template>

<script setup lang="ts">
// 个人中心收敛子页: 密码修改(原 user.vue 内联表单迁出)。
import { reactive, ref } from 'vue'
import { showToast } from 'vant'

definePageMeta({ middleware: ['member-auth'] })
useSeoMeta({ title: '修改密码 | 公文库', robots: 'noindex' })

const router = useRouter()
const api = useApi()

const savingPwd = ref(false)
const pwd = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

async function savePassword() {
  if (pwd.newPassword.length < 6 || pwd.newPassword.length > 20) { showToast('新密码长度 6-20 位'); return }
  if (pwd.newPassword !== pwd.confirmPassword) { showToast('两次输入的新密码不一致'); return }
  savingPwd.value = true
  try {
    await api.memberChangePassword(pwd.oldPassword, pwd.newPassword)
    pwd.oldPassword = pwd.newPassword = pwd.confirmPassword = ''
    showToast('密码修改成功')
    router.back()
  } catch (e: any) { showToast(e?.message || '修改失败') }
  finally { savingPwd.value = false }
}
</script>

<style scoped>
.blk-btn { margin: 14px 14px 4px; }
</style>
