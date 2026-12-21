<template>
  <div class="auth-page">
    <div class="auth-card">
      <h1 class="auth-title">会员登录</h1>
      <p class="auth-sub">公文库 · C 端会员中心</p>

      <van-form @submit="onSubmit">
        <van-cell-group inset>
          <van-field
            v-model="form.account" name="account" label="账号"
            placeholder="注册号 / 手机号 / 邮箱" :rules="[{ required: true, message: '请输入账号' }]"
          />
          <van-field
            v-model="form.password" type="password" name="password" label="密码"
            placeholder="登录密码" :rules="[{ required: true, message: '请输入密码' }]"
          />
        </van-cell-group>
        <div class="auth-btn">
          <van-button block round color="#1677ff" native-type="submit" :loading="loading">登 录</van-button>
        </div>
      </van-form>

      <div class="auth-links">
        <NuxtLink to="/register">免费注册</NuxtLink>
        <span class="sep">|</span>
        <a @click="showToast('忘记密码请联系管理员重置')">忘记密码</a>
      </div>
      <div class="auth-foot"><NuxtLink to="/">返回首页</NuxtLink></div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { showToast } from 'vant'

useSeoMeta({
  title: '会员登录 | 公文库',
  description: '公文库会员登录：注册号 / 手机号 / 邮箱 + 密码登录，登录后可在线开通会员套餐。',
})

const router = useRouter()
const route = useRoute()
const api = useApi()
const { save } = useMemberSession()
const loading = ref(false)
const form = reactive({ account: '', password: '' })

async function onSubmit() {
  loading.value = true
  try {
    const d = await api.memberLogin({ account: form.account.trim(), password: form.password })
    save(d)
    showToast('登录成功')
    const redirect = typeof route.query.redirect === 'string' && route.query.redirect.startsWith('/') ? route.query.redirect : '/user'
    router.replace(redirect)
  } catch (e: any) {
    showToast(e?.message || '登录失败')
  } finally { loading.value = false }
}
</script>

<style scoped>
.auth-page { min-height: 100vh; display: flex; align-items: center; justify-content: center; padding: 24px; }
.auth-card { width: 100%; max-width: 400px; background: rgba(255,255,255,0.7); border: 1px solid rgba(255,255,255,0.45); border-radius: 14px; box-shadow: 0 12px 36px rgba(87,66,27,.12); padding: 30px 18px 18px; }
.auth-title { font-size: 22px; color: rgba(0,0,0,0.88); text-align: center; letter-spacing: 4px; margin: 0 0 4px; }
.auth-sub { font-size: 12px; color: rgba(0,0,0,0.6); text-align: center; margin: 0 0 20px; }
.auth-btn { margin: 20px 14px 8px; }
.auth-links { display: flex; justify-content: center; gap: 10px; font-size: 13px; }
.auth-links a { color: #1677ff; cursor: pointer; text-decoration: none; }
.auth-links .sep { color: #ddd2b8; }
.auth-foot { text-align: center; margin-top: 14px; font-size: 12px; }
.auth-foot a { color: rgba(0,0,0,0.6); text-decoration: none; }
</style>
