<template>
  <div class="mc-page">
    <div class="mc-card">
      <div class="mc-head">
        <h2 class="mc-title">会员登录</h2>
        <p class="mc-sub">公文库 · C 端会员中心</p>
      </div>

      <el-form ref="formRef" :model="form" size="large" @submit.prevent="onSubmit">
        <el-form-item prop="account" :rules="[{ required: true, message: '请输入注册号/手机号/邮箱', trigger: 'blur' }]">
          <el-input v-model="form.account" placeholder="注册号/手机号/邮箱" :prefix-icon="IconUser" clearable />
        </el-form-item>
        <el-form-item prop="password" :rules="[{ required: true, message: '请输入登录密码', trigger: 'blur' }]">
          <el-input v-model="form.password" type="password" placeholder="登录密码" :prefix-icon="IconLock" show-password @keyup.enter="onSubmit" />
        </el-form-item>

        <div class="mc-row-between">
          <el-checkbox v-model="form.remember">一周免登陆</el-checkbox>
          <el-link type="primary" :underline="false" class="mc-link" @click="forgotPassword">忘记密码</el-link>
        </div>

        <el-button type="primary" class="mc-btn" :loading="loading" @click="onSubmit">登 录</el-button>
      </el-form>

      <div class="mc-row-between mc-extra">
        <span class="mc-tip">还没有账号？</span>
        <el-link type="primary" :underline="false" class="mc-link" @click="router.push({ name: 'MemberRegister', query: route.query })">免费注册</el-link>
      </div>

      <el-divider class="mc-divider">其他方式</el-divider>
      <div class="mc-social">
        <button v-for="s in socials" :key="s.key" class="mc-social-btn" :title="s.label" @click="notOpen(s.label)">
          <component :is="s.icon" :size="18" />
        </button>
      </div>

      <div class="mc-foot">
        <el-link :underline="false" class="mc-link" @click="router.push('/calendar')">返回挂历</el-link>
      </div>
    </div>

    <!-- 沉睡导入账号: 首登强制改密 -->
    <el-dialog v-model="forceVisible" title="首次登录，请修改密码" width="420px" :close-on-click-modal="false" :show-close="false">
      <p class="mc-force-tip">您的账号为历史导入账号，为保障安全，请设置新密码后再继续使用。</p>
      <el-form ref="forceFormRef" :model="forceForm" label-width="80px">
        <el-form-item label="旧密码">
          <el-input v-model="forceForm.oldPassword" type="password" show-password placeholder="当前登录密码" />
        </el-form-item>
        <el-form-item label="新密码" :rules="[{ required: true, message: '请输入新密码(至少6位)', trigger: 'blur' }]" prop="newPassword">
          <el-input v-model="forceForm.newPassword" type="password" show-password placeholder="至少 6 位" />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input v-model="forceForm.confirmPassword" type="password" show-password placeholder="再次输入新密码" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button type="primary" :loading="forceLoading" @click="submitForceChange">确认修改</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { MateMessage } from '@matecloud/ui'
import {
  User as IconUser, Lock as IconLock,
  MessageCircle as IconWechat, Globe as IconGlobe, AtSign as IconAt, Send as IconSend,
} from 'lucide-vue-next'
import type { FormInstance } from 'element-plus'
import { memberAuthApi, memberSelfApi, saveMemberSession, clearMemberSession } from '@matecloud/core'

defineOptions({ name: 'MemberLoginView' })

const router = useRouter()
const route = useRoute()
const formRef = ref<FormInstance>()
const loading = ref(false)
const form = reactive({ account: '', password: '', remember: false })

/** 登录成功后的落地页: 优先 redirect(挂历深链), 否则个人中心。 */
function targetAfterLogin(): string {
  const redirect = route.query.redirect as string | undefined
  return redirect && redirect.startsWith('/') ? redirect : '/member/me'
}

// ---- 强制改密(历史 MD5 沉睡账号) ----
const forceVisible = ref(false)
const forceLoading = ref(false)
const forceFormRef = ref<FormInstance>()
const forceForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

async function onSubmit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    const res = await memberAuthApi.login({
      account: form.account.trim(),
      password: form.password,
      remember: form.remember,
    })
    const d = res.data
    saveMemberSession(d)
    if (d.pwdChangeRequired) {
      // 已登录但必须改密: 旧密码即刚输入的密码, 预填减少重复输入
      forceForm.oldPassword = form.password
      forceVisible.value = true
      MateMessage.warning('该账号需要修改密码后才能继续使用')
      return
    }
    MateMessage.success('登录成功')
    router.replace(targetAfterLogin())
  } catch (e: any) {
    MateMessage.error(e?.msg || '登录失败')
  } finally {
    loading.value = false
  }
}

async function submitForceChange() {
  if (forceForm.newPassword.length < 6) { MateMessage.warning('新密码至少 6 位'); return }
  if (forceForm.newPassword !== forceForm.confirmPassword) { MateMessage.warning('两次输入的密码不一致'); return }
  forceLoading.value = true
  try {
    await memberSelfApi.changePassword(forceForm.oldPassword, forceForm.newPassword)
    forceVisible.value = false
    MateMessage.success('密码已修改')
    router.replace(targetAfterLogin())
  } catch (e: any) {
    // 改密失败(如旧密码不符)则中断会话, 要求重新登录
    MateMessage.error(e?.msg || '修改密码失败')
    clearMemberSession()
    forceVisible.value = false
  } finally {
    forceLoading.value = false
  }
}

function forgotPassword() {
  MateMessage.info('忘记密码请联系管理员重置，或使用手机号 + 原密码登录后修改')
}

// ---- 社交登录: 本轮 UI 占位 ----
const socials = [
  { key: 'qq', label: 'QQ', icon: IconAt },
  { key: 'weibo', label: '微博', icon: IconGlobe },
  { key: 'baidu', label: '百度', icon: IconSend },
  { key: 'wechat', label: '微信', icon: IconWechat },
]
function notOpen(name: string) {
  MateMessage.info(`${name} 登录暂未开通`)
}
</script>

<style scoped>
.mc-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(160deg, #f5f0e8 0%, #e8e2d5 60%, #ded5c4 100%);
  padding: 24px;
}
.mc-card {
  width: 100%;
  max-width: 420px;
  background: #fffdf8;
  border: 1px solid #e5dcc8;
  border-radius: 14px;
  box-shadow: 0 12px 36px rgba(87, 66, 27, 0.12);
  padding: 36px 32px 24px;
}
.mc-head { text-align: center; margin-bottom: 24px; }
.mc-title { font-size: 24px; color: #5c4a1e; margin: 0 0 6px; letter-spacing: 4px; }
.mc-sub { font-size: 13px; color: #9a8c6d; margin: 0; }
.mc-row-between { display: flex; align-items: center; justify-content: space-between; }
.mc-link { font-size: 13px; }
.mc-btn { width: 100%; margin-top: 12px; letter-spacing: 8px; }
.mc-extra { margin-top: 14px; }
.mc-tip { font-size: 13px; color: #9a8c6d; }
.mc-divider :deep(.el-divider__text) { background: #fffdf8; color: #b3a684; font-size: 12px; }
.mc-social { display: flex; justify-content: center; gap: 18px; }
.mc-social-btn {
  width: 40px; height: 40px; border-radius: 50%;
  border: 1px solid #ddd2b8; background: #fff; color: #8a7a55;
  display: inline-flex; align-items: center; justify-content: center;
  cursor: pointer; transition: all .15s;
}
.mc-social-btn:hover { border-color: #b79b56; color: #b79b56; }
.mc-foot { text-align: center; margin-top: 20px; }
.mc-force-tip { font-size: 13px; color: #b45309; margin: 0 0 14px; }
</style>
