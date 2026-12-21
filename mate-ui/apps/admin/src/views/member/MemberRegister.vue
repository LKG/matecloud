<template>
  <div class="mc-page">
    <div class="mc-card">
      <div class="mc-head">
        <h2 class="mc-title">会员注册</h2>
        <p class="mc-sub">创建账号，加入公文库会员中心</p>
      </div>

      <el-form ref="formRef" :model="form" label-width="86px" size="large">
        <el-form-item label="帐号名" prop="username" :rules="usernameRule">
          <el-input v-model="form.username" placeholder="选填；留空由系统自动分配" clearable />
          <div class="mc-help">仅限字母/数字/下划线，不能为纯数字</div>
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="form.email" placeholder="选填，可用于账号找回" clearable />
        </el-form-item>
        <el-form-item label="手机号码" prop="mobile" :rules="mobileRule">
          <el-input v-model="form.mobile" placeholder="请输入手机号码" clearable />
        </el-form-item>
        <el-form-item label="短信验证码" prop="smsCode">
          <div class="mc-sms-row">
            <el-input v-model="form.smsCode" placeholder="6 位验证码" />
            <el-button :disabled="smsCountdown > 0" @click="sendSms">
              {{ smsCountdown > 0 ? `重新获取(${smsCountdown}s)` : '获取验证码' }}
            </el-button>
          </div>
        </el-form-item>
        <el-form-item label="登录密码" prop="password" :rules="pwdRule">
          <el-input v-model="form.password" type="password" show-password placeholder="6-20 位" />
        </el-form-item>
        <el-form-item label="确认密码" prop="confirmPassword">
          <el-input v-model="form.confirmPassword" type="password" show-password placeholder="再次输入密码" />
        </el-form-item>
        <el-form-item label="推荐人" prop="referee">
          <el-input v-model="form.referee" placeholder="选填，推荐人帐号或手机号" clearable />
        </el-form-item>
        <el-form-item label="QQ" prop="qq">
          <el-input v-model="form.qq" placeholder="选填" clearable />
        </el-form-item>
        <el-form-item>
          <el-checkbox v-model="form.agree">
            我已阅读并同意<el-link type="primary" :underline="false" @click.prevent="notOpen('用户协议')">《用户协议》</el-link>与<el-link type="primary" :underline="false" @click.prevent="notOpen('隐私政策')">《隐私政策》</el-link>
          </el-checkbox>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" class="mc-btn" :loading="loading" @click="onSubmit">注 册</el-button>
        </el-form-item>
      </el-form>

      <div class="mc-row-between mc-extra">
        <el-link :underline="false" class="mc-link" @click="quickVisible = true">手机号码快捷注册 »</el-link>
        <span class="mc-tip">已有账号？<el-link type="primary" :underline="false" class="mc-link" @click="router.push({ name: 'MemberLogin', query: route.query })">立即登录</el-link></span>
      </div>
      <div class="mc-foot">
        <el-link :underline="false" class="mc-link" @click="router.push('/calendar')">返回挂历</el-link>
      </div>
    </div>

    <!-- 快捷注册: 手机号 + 验证码 + 密码, 账号自动 q_ 前缀 -->
    <el-dialog v-model="quickVisible" title="手机号码快捷注册" width="400px">
      <el-form ref="quickFormRef" :model="quickForm" label-width="0">
        <el-form-item prop="mobile" :rules="mobileRule">
          <el-input v-model="quickForm.mobile" placeholder="手机号码" :prefix-icon="IconPhone" clearable />
        </el-form-item>
        <el-form-item prop="smsCode">
          <div class="mc-sms-row">
            <el-input v-model="quickForm.smsCode" placeholder="短信验证码" :prefix-icon="IconMessage" />
            <el-button :disabled="quickCountdown > 0" @click="sendQuickSms">
              {{ quickCountdown > 0 ? `重新获取(${quickCountdown}s)` : '获取验证码' }}
            </el-button>
          </div>
        </el-form-item>
        <el-form-item prop="password" :rules="pwdRule">
          <el-input v-model="quickForm.password" type="password" show-password placeholder="设置登录密码(6-20位)" :prefix-icon="IconLock" />
        </el-form-item>
        <el-form-item>
          <div class="mc-help" style="margin:0">账号将由系统自动分配，注册后可在个人中心修改</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="quickVisible = false">取消</el-button>
        <el-button type="primary" :loading="quickLoading" @click="onQuickSubmit">快捷注册</el-button>
      </template>
    </el-dialog>

    <!-- 图形滑块验证码(真实校验, 通过后携带 captchaVerification 提交) -->
    <SliderCaptcha ref="captchaRef" @verified="onCaptchaVerified" @cancel="onCaptchaCancel" />
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { MateMessage } from '@matecloud/ui'
import {
  Smartphone as IconPhone, MessageSquare as IconMessage, Lock as IconLock,
} from 'lucide-vue-next'
import type { FormInstance } from 'element-plus'
import { memberAuthApi, saveMemberSession, SliderCaptcha } from '@matecloud/core'

defineOptions({ name: 'MemberRegisterView' })

const router = useRouter()
const route = useRoute()

const mobileRule = [{ pattern: /^1\d{10}$/, message: '请输入正确的手机号', trigger: 'blur' }]
const pwdRule = [{ min: 6, max: 20, message: '密码长度 6-20 位', trigger: 'blur' }]
// 自定义帐号名: 选填; 填了则仅限字母/数字/下划线, 不能纯数字, 4-32 位(与后端 MemberAuthService 同规则)
const usernameRule = [{ validator: (_r: any, v: string, cb: any) => {
  if (!v) return cb()
  if (!/^[A-Za-z0-9_]+$/.test(v)) return cb(new Error('帐号名不能包含特殊字符'))
  if (/^\d+$/.test(v)) return cb(new Error('帐号名不能为纯数字'))
  if (v.length < 4 || v.length > 32) return cb(new Error('帐号名长度需 4-32 位'))
  cb()
}, trigger: 'blur' }]

const formRef = ref<FormInstance>()
const loading = ref(false)
const form = reactive({
  username: '', email: '', mobile: '', smsCode: '', password: '', confirmPassword: '',
  referee: '', qq: '', agree: false,
})

// ---- 短信验证码(dev mock: 固定码 123456, 仅后端日志) ----
const smsCountdown = ref(0)
const quickCountdown = ref(0)
let smsTimer: ReturnType<typeof setInterval> | null = null
let quickTimer: ReturnType<typeof setInterval> | null = null

function startCountdown(target: { value: number }, t: 'sms' | 'quick') {
  target.value = 60
  const timer = setInterval(() => {
    target.value -= 1
    if (target.value <= 0) {
      if (t === 'sms' && smsTimer) clearInterval(smsTimer)
      if (t === 'quick' && quickTimer) clearInterval(quickTimer)
    }
  }, 1000)
  if (t === 'sms') { smsTimer = timer } else { quickTimer = timer }
}

async function sendSms() {
  if (!/^1\d{10}$/.test(form.mobile)) { MateMessage.warning('请先输入正确的手机号'); return }
  try {
    await memberAuthApi.sendSms(form.mobile)
    MateMessage.success('验证码已发送(开发环境固定 123456)')
    startCountdown(smsCountdown, 'sms')
  } catch (e: any) {
    MateMessage.error(e?.msg || '发送失败')
  }
}

async function sendQuickSms() {
  if (!/^1\d{10}$/.test(quickForm.mobile)) { MateMessage.warning('请先输入正确的手机号'); return }
  try {
    await memberAuthApi.sendSms(quickForm.mobile)
    MateMessage.success('验证码已发送(开发环境固定 123456)')
    startCountdown(quickCountdown, 'quick')
  } catch (e: any) {
    MateMessage.error(e?.msg || '发送失败')
  }
}

// ---- 完整注册(先过滑块验证码) ----
const captchaRef = ref<InstanceType<typeof SliderCaptcha> | null>(null)
let pendingMode: 'full' | 'quick' | null = null

async function onSubmit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  if (form.password !== form.confirmPassword) { MateMessage.warning('两次输入的密码不一致'); return }
  if (!form.agree) { MateMessage.warning('请先阅读并同意用户协议'); return }
  pendingMode = 'full'
  captchaRef.value?.open()
}

async function onCaptchaVerified(token: string) {
  const mode = pendingMode
  pendingMode = null
  if (mode === 'full') await doRegister(token)
  else if (mode === 'quick') await doQuickRegister(token)
}

function onCaptchaCancel() {
  pendingMode = null
  loading.value = false
  quickLoading.value = false
}

async function doRegister(captchaVerification: string) {
  loading.value = true
  try {
    const res = await memberAuthApi.register({
      mobile: form.mobile,
      password: form.password,
      username: form.username.trim() || undefined,
      registerType: form.username.trim() ? 'MANUAL' : 'QUICK',
      email: form.email.trim() || undefined,
      referee: form.referee.trim() || undefined,
      qq: form.qq.trim() || undefined,
      channel: 'web',
      captchaVerification,
      smsCode: form.smsCode || undefined,
    })
    afterRegister(res.data)
  } catch (e: any) {
    MateMessage.error(e?.msg || '注册失败')
  } finally {
    loading.value = false
  }
}

function afterRegister(d: any) {
  saveMemberSession(d)
  MateMessage.success(`注册成功，账号：${d?.member?.username || ''}`)
  router.replace(redirectTarget())
}

function redirectTarget(): string {
  const redirect = route.query.redirect as string | undefined
  return redirect && redirect.startsWith('/') ? redirect : '/member/me'
}

// ---- 快捷注册 ----
const quickVisible = ref(false)
const quickLoading = ref(false)
const quickFormRef = ref<FormInstance>()
const quickForm = reactive({ mobile: '', smsCode: '', password: '' })

async function onQuickSubmit() {
  const valid = await quickFormRef.value?.validate().catch(() => false)
  if (!valid) return
  if (quickForm.password.length < 6) { MateMessage.warning('密码至少 6 位'); return }
  pendingMode = 'quick'
  captchaRef.value?.open()
}

async function doQuickRegister(captchaVerification: string) {
  quickLoading.value = true
  try {
    const res = await memberAuthApi.register({
      mobile: quickForm.mobile,
      password: quickForm.password,
      smsCode: quickForm.smsCode || undefined,
      captchaVerification,
      registerType: 'QUICK',
      channel: 'quick',
    })
    quickVisible.value = false
    afterRegister(res.data)
  } catch (e: any) {
    MateMessage.error(e?.msg || '注册失败')
  } finally {
    quickLoading.value = false
  }
}

function notOpen(name: string) {
  MateMessage.info(`${name}页面建设中，敬请期待`)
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
  max-width: 520px;
  background: #fffdf8;
  border: 1px solid #e5dcc8;
  border-radius: 14px;
  box-shadow: 0 12px 36px rgba(87, 66, 27, 0.12);
  padding: 36px 32px 24px;
}
.mc-head { text-align: center; margin-bottom: 24px; }
.mc-title { font-size: 24px; color: #5c4a1e; margin: 0 0 6px; letter-spacing: 4px; }
.mc-sub { font-size: 13px; color: #9a8c6d; margin: 0; }
.mc-help { font-size: 12px; color: #b3a684; line-height: 1.6; }
.mc-sms-row { display: flex; gap: 10px; width: 100%; }
.mc-btn { width: 100%; letter-spacing: 8px; }
.mc-row-between { display: flex; align-items: center; justify-content: space-between; }
.mc-extra { margin-top: 6px; }
.mc-link { font-size: 13px; }
.mc-tip { font-size: 13px; color: #9a8c6d; }
.mc-foot { text-align: center; margin-top: 16px; }
</style>
