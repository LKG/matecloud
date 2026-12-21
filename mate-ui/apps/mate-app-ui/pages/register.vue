<template>
  <div class="auth-page">
    <div class="auth-card">
      <h1 class="auth-title">会员注册</h1>
      <p class="auth-sub">创建账号，加入公文库会员中心</p>

      <van-form ref="formRef" @submit="onSubmit">
        <van-cell-group inset>
          <van-field
            v-model="form.username" label="帐号名" placeholder="选填；留空系统自动分配"
            :rules="[{ validator: v => !v || (/^[A-Za-z0-9_]+$/.test(v) && !/^\d+$/.test(v) && v.length >= 4 && v.length <= 32), message: '字母/数字/下划线, 非纯数字, 4-32位' }]"
          />
          <van-field
            v-model="form.mobile" type="tel" label="手机号" placeholder="请输入手机号码"
            :rules="[{ pattern: /^1\d{10}$/, message: '请输入正确的手机号' }]"
          />
          <van-field v-model="form.smsCode" label="验证码" placeholder="6 位短信验证码">
            <template #button>
              <van-button size="mini" plain type="primary" :disabled="countdown > 0" @click="sendSms">
                {{ countdown > 0 ? `${countdown}s` : '获取验证码' }}
              </van-button>
            </template>
          </van-field>
          <van-field
            v-model="form.password" type="password" label="密码" placeholder="6-20 位"
            :rules="[{ validator: v => v.length >= 6 && v.length <= 20, message: '密码长度 6-20 位' }]"
          />
          <van-field
            v-model="form.confirmPassword" type="password" label="确认密码" placeholder="再次输入密码"
            :rules="[{ validator: v => v === form.password, message: '两次密码不一致' }]"
          />
          <van-field v-model="form.email" label="邮箱" placeholder="选填，可用于账号找回" />
          <van-field v-model="form.referee" label="推荐人" placeholder="选填，推荐人帐号或手机号" />
        </van-cell-group>
        <div class="agree-row">
          <van-checkbox v-model="form.agree" shape="square" icon-size="16" checked-color="#1677ff">
            <span class="agree-text">我已阅读并同意《用户协议》与《隐私政策》</span>
          </van-checkbox>
        </div>
        <div class="auth-btn">
          <van-button block round color="#1677ff" native-type="submit" :loading="loading">注 册</van-button>
        </div>
      </van-form>

      <div class="auth-links">
        <span class="tip">已有账号？</span><NuxtLink to="/login">立即登录</NuxtLink>
      </div>
      <div class="auth-foot"><NuxtLink to="/">返回首页</NuxtLink></div>
    </div>

    <SliderCaptcha ref="captchaRef" @verified="onCaptchaVerified" @cancel="loading = false" />
  </div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, reactive, ref } from 'vue'
import { showToast } from 'vant'
import SliderCaptcha from '~/components/SliderCaptcha.vue'
import { maskAccount } from '~/utils/fmt'

useSeoMeta({
  title: '会员注册 | 公文库',
  description: '注册公文库会员：手机号快捷注册，注册即赠优惠券，可在线开通会员套餐。',
})

const router = useRouter()
const route = useRoute()
const api = useApi()
const { save } = useMemberSession()

const formRef = ref()
const captchaRef = ref<InstanceType<typeof SliderCaptcha> | null>(null)
const loading = ref(false)
const form = reactive({
  username: '', mobile: '', smsCode: '', password: '', confirmPassword: '',
  email: '', referee: '', agree: false,
})

// ---- 短信验证码(dev mock: 固定码 123456) ----
const countdown = ref(0)
let timer: ReturnType<typeof setInterval> | null = null
onBeforeUnmount(() => { if (timer) clearInterval(timer) })

async function sendSms() {
  if (!/^1\d{10}$/.test(form.mobile)) { showToast('请先输入正确的手机号'); return }
  try {
    await api.memberSendSms(form.mobile)
    showToast('验证码已发送(开发环境固定 123456)')
    countdown.value = 60
    timer = setInterval(() => { if (--countdown.value <= 0 && timer) clearInterval(timer) }, 1000)
  } catch (e: any) { showToast(e?.message || '发送失败') }
}

async function onSubmit() {
  if (!form.agree) { showToast('请先阅读并同意用户协议'); return }
  loading.value = true
  captchaRef.value?.open()
}

async function onCaptchaVerified(captchaVerification: string) {
  try {
    const d = await api.memberRegister({
      mobile: form.mobile,
      password: form.password,
      username: form.username.trim() || undefined,
      registerType: form.username.trim() ? 'MANUAL' : 'QUICK',
      email: form.email.trim() || undefined,
      referee: form.referee.trim() || undefined,
      channel: 'web',
      smsCode: form.smsCode || undefined,
      captchaVerification,
    })
    save(d)
    showToast(`注册成功，账号：${maskAccount(d?.member?.username)}`)
    const redirect = typeof route.query.redirect === 'string' && route.query.redirect.startsWith('/') ? route.query.redirect : '/user'
    router.replace(redirect)
  } catch (e: any) {
    showToast(e?.message || '注册失败')
  } finally { loading.value = false }
}
</script>

<style scoped>
.auth-page { min-height: 100vh; display: flex; align-items: center; justify-content: center; padding: 24px 12px; }
.auth-card { width: 100%; max-width: 460px; background: rgba(255,255,255,0.7); border: 1px solid rgba(255,255,255,0.45); border-radius: 14px; box-shadow: 0 12px 36px rgba(87,66,27,.12); padding: 28px 10px 16px; }
.auth-title { font-size: 22px; color: rgba(0,0,0,0.88); text-align: center; letter-spacing: 4px; margin: 0 0 4px; }
.auth-sub { font-size: 12px; color: rgba(0,0,0,0.6); text-align: center; margin: 0 0 18px; }
.agree-row { margin: 14px 16px 0; }
.agree-text { font-size: 12px; color: rgba(0,0,0,0.6); }
.auth-btn { margin: 16px 14px 6px; }
.auth-links { display: flex; justify-content: center; gap: 6px; font-size: 13px; }
.auth-links a { color: #1677ff; text-decoration: none; }
.auth-links .tip { color: rgba(0,0,0,0.6); }
.auth-foot { text-align: center; margin-top: 12px; font-size: 12px; }
.auth-foot a { color: rgba(0,0,0,0.6); text-decoration: none; }
</style>
