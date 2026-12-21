<template>
  <div class="mc-page">
    <div class="mc-wrap" v-loading="loading">
      <!-- 头部资料卡 -->
      <div class="mc-hero">
        <el-avatar :size="64" :src="member?.avatar || undefined">{{ (member?.nickname || '会')[0] }}</el-avatar>
        <div class="mc-hero-info">
          <div class="mc-hero-name">{{ member?.nickname || member?.username || '会员' }}</div>
          <div class="mc-hero-sub">
            账号 {{ maskAccount(member?.username) }} · NO.{{ member?.memberNo || '-' }}
            <el-tag v-if="member?.levelName" size="small" effect="light" class="mc-level">{{ member.levelName }}</el-tag>
            <el-tag v-if="member?.isVip" size="small" type="warning" effect="light">VIP</el-tag>
          </div>
        </div>
        <div class="mc-hero-actions">
          <el-button size="small" type="danger" plain @click="doLogout">退出登录</el-button>
        </div>
      </div>

      <!-- 沉睡账号强制改密提醒 -->
      <el-alert
        v-if="member?.requirePwdChange === 1"
        type="warning" show-icon :closable="false" class="mc-alert"
        title="该账号尚未完成密码升级，请尽快在下方修改密码"
      />

      <!-- 积分/签到概览 -->
      <div class="mc-stats">
        <div class="mc-stat"><span class="mc-stat-num">{{ member?.points ?? 0 }}</span><span class="mc-stat-label">积分</span></div>
        <div class="mc-stat"><span class="mc-stat-num">{{ member?.growth ?? 0 }}</span><span class="mc-stat-label">成长值</span></div>
        <div class="mc-stat"><span class="mc-stat-num">{{ member?.continuousSignDays ?? 0 }}</span><span class="mc-stat-label">连续签到</span></div>
        <div class="mc-stat"><span class="mc-stat-num">{{ member?.totalSignDays ?? 0 }}</span><span class="mc-stat-label">累计签到</span></div>
        <el-button type="primary" size="small" :loading="signing" :disabled="signedToday" @click="doSignIn">
          {{ signedToday ? '今日已签到' : '立即签到' }}
        </el-button>
      </div>

      <div class="mc-cols">
        <!-- 资料编辑 -->
        <el-card shadow="never" class="mc-card-blk">
          <template #header><span class="mc-blk-title">基础资料</span></template>
          <el-form ref="profileFormRef" :model="profileForm" label-width="80px">
            <el-form-item label="昵称"><el-input v-model="profileForm.nickname" clearable /></el-form-item>
            <el-form-item label="邮箱">
              <el-input v-model="profileForm.email" placeholder="用于账号找回" clearable />
            </el-form-item>
            <el-form-item label="性别">
              <el-radio-group v-model="profileForm.gender">
                <el-radio :value="0">保密</el-radio><el-radio :value="1">男</el-radio><el-radio :value="2">女</el-radio>
              </el-radio-group>
            </el-form-item>
            <el-form-item label="生日">
              <el-date-picker v-model="profileForm.birthday" type="date" value-format="YYYY-MM-DD" placeholder="选择生日" />
            </el-form-item>
            <el-form-item label="QQ"><el-input v-model="profileForm.qq" clearable /></el-form-item>
            <el-form-item label="头像URL"><el-input v-model="profileForm.avatar" clearable /></el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="savingProfile" @click="saveProfile">保存资料</el-button>
            </el-form-item>
          </el-form>
        </el-card>

        <!-- 修改密码 -->
        <el-card shadow="never" class="mc-card-blk">
          <template #header><span class="mc-blk-title">修改密码</span></template>
          <el-form ref="pwdFormRef" :model="pwdForm" label-width="90px">
            <el-form-item label="当前密码">
              <el-input v-model="pwdForm.oldPassword" type="password" show-password />
            </el-form-item>
            <el-form-item label="新密码">
              <el-input v-model="pwdForm.newPassword" type="password" show-password placeholder="6-20 位" />
            </el-form-item>
            <el-form-item label="确认新密码">
              <el-input v-model="pwdForm.confirmPassword" type="password" show-password />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" :loading="savingPwd" @click="savePassword">修改密码</el-button>
              <span class="mc-help">历史导入账号修改密码后将自动完成安全升级</span>
            </el-form-item>
          </el-form>

          <el-descriptions :column="1" size="small" class="mc-desc" border>
            <el-descriptions-item label="手机号">{{ maskMobile(member?.mobile) }}</el-descriptions-item>
            <el-descriptions-item label="注册渠道">{{ member?.channel || member?.registerSource || '-' }}</el-descriptions-item>
            <el-descriptions-item label="推荐人">{{ member?.referee || '-' }}</el-descriptions-item>
            <el-descriptions-item label="上次登录">{{ member?.lastLoginAt || '-' }}</el-descriptions-item>
          </el-descriptions>
        </el-card>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { MateMessage } from '@matecloud/ui'
import type { FormInstance } from 'element-plus'
import {
  memberAuthApi, memberSelfApi, clearMemberSession, getMemberId, isMemberLoggedIn, MEMBER_NAME_KEY,
} from '@matecloud/core'
import type { Member } from '@matecloud/core'

defineOptions({ name: 'MemberCenterView' })

const router = useRouter()
const loading = ref(false)
const member = ref<Member | null>(null)

// 展示脱敏: 手机号 138****6248 / 账号前3后2中间打码
function maskMobile(v?: string | null): string {
  if (!v) return '-'
  const s = String(v).trim()
  return s.length >= 7 ? `${s.slice(0, 3)}****${s.slice(-4)}` : s
}
function maskAccount(v?: string | null): string {
  if (!v) return '-'
  const s = String(v).trim()
  if (s.length <= 3) return `${s[0]}**`
  return `${s.slice(0, 3)}****${s.slice(-2)}`
}

const signedToday = computed(() => {
  const today = new Date()
  const ymd = `${today.getFullYear()}-${String(today.getMonth() + 1).padStart(2, '0')}-${String(today.getDate()).padStart(2, '0')}`
  return member.value?.lastSignInDate === ymd
})

async function load() {
  loading.value = true
  try {
    const res = await memberSelfApi.info(getMemberId() || undefined)
    member.value = res.data
    syncForm()
  } catch (e: any) {
    MateMessage.error(e?.msg || '加载会员信息失败')
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  if (isMemberLoggedIn()) load()
})

// ---- 资料编辑 ----
const profileFormRef = ref<FormInstance>()
const savingProfile = ref(false)
const profileForm = reactive({ nickname: '', email: '', gender: 0, birthday: '', qq: '', avatar: '' })

function syncForm() {
  const m = member.value
  if (!m) return
  profileForm.nickname = m.nickname || ''
  profileForm.email = m.email || ''
  profileForm.gender = m.gender ?? 0
  profileForm.birthday = m.birthday || ''
  profileForm.qq = m.qq || ''
  profileForm.avatar = m.avatar || ''
}

async function saveProfile() {
  if (profileForm.email && !/^[\w.%+-]+@[\w.-]+\.[A-Za-z]{2,}$/.test(profileForm.email)) {
    MateMessage.warning('邮箱格式不正确'); return
  }
  savingProfile.value = true
  try {
    const res = await memberSelfApi.updateProfile(
      { ...profileForm },
      member.value?.id || getMemberId() || undefined,
    )
    member.value = res.data
    // 同步侧边展示名缓存(不碰 token)
    const name = res.data?.nickname || res.data?.username || '会员'
    localStorage.setItem(MEMBER_NAME_KEY, name)
    MateMessage.success('资料已更新')
  } catch (e: any) {
    MateMessage.error(e?.msg || '保存失败')
  } finally {
    savingProfile.value = false
  }
}

// ---- 修改密码 ----
const pwdFormRef = ref<FormInstance>()
const savingPwd = ref(false)
const pwdForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })

async function savePassword() {
  if (!pwdForm.oldPassword) { MateMessage.warning('请输入当前密码'); return }
  if (pwdForm.newPassword.length < 6 || pwdForm.newPassword.length > 20) { MateMessage.warning('新密码长度 6-20 位'); return }
  if (pwdForm.newPassword !== pwdForm.confirmPassword) { MateMessage.warning('两次输入的新密码不一致'); return }
  savingPwd.value = true
  try {
    await memberSelfApi.changePassword(pwdForm.oldPassword, pwdForm.newPassword, member.value?.id || getMemberId() || undefined)
    pwdForm.oldPassword = pwdForm.newPassword = pwdForm.confirmPassword = ''
    MateMessage.success('密码修改成功，账号已完成安全升级')
    load()
  } catch (e: any) {
    MateMessage.error(e?.msg || '修改失败')
  } finally {
    savingPwd.value = false
  }
}

// ---- 签到 ----
const signing = ref(false)
async function doSignIn() {
  signing.value = true
  try {
    const res = await memberSelfApi.signIn(member.value?.id || getMemberId() || undefined)
    MateMessage.success(`签到成功，获得 ${res.data?.pointsGain ?? 0} 积分`)
    load()
  } catch (e: any) {
    MateMessage.error(e?.msg || '签到失败')
  } finally {
    signing.value = false
  }
}

async function doLogout() {
  try { await memberAuthApi.logout() } catch { /* 会话已失效也继续清理本地 */ }
  clearMemberSession()
  MateMessage.success('已退出登录')
  router.replace('/member/login')
}
</script>

<style scoped>
.mc-page {
  min-height: 100vh;
  background: linear-gradient(160deg, #f5f0e8 0%, #e8e2d5 60%, #ded5c4 100%);
  padding: 32px 16px;
}
.mc-wrap { max-width: 960px; margin: 0 auto; }
.mc-hero {
  display: flex; align-items: center; gap: 18px;
  background: #fffdf8; border: 1px solid #e5dcc8; border-radius: 14px;
  padding: 20px 24px; box-shadow: 0 8px 24px rgba(87, 66, 27, 0.08);
}
.mc-hero-info { flex: 1; }
.mc-hero-name { font-size: 20px; font-weight: 600; color: #5c4a1e; }
.mc-hero-sub { font-size: 12px; color: #9a8c6d; margin-top: 4px; display: flex; align-items: center; gap: 6px; flex-wrap: wrap; }
.mc-level { margin-left: 4px; }
.mc-alert { margin-top: 14px; }
.mc-stats {
  display: flex; align-items: center; gap: 28px; margin-top: 14px;
  background: #fffdf8; border: 1px solid #e5dcc8; border-radius: 14px; padding: 16px 24px;
}
.mc-stat { display: flex; flex-direction: column; align-items: center; }
.mc-stat-num { font-size: 22px; font-weight: 700; color: #b79b56; }
.mc-stat-label { font-size: 12px; color: #9a8c6d; }
.mc-stat:last-of-type { margin-right: auto; }
.mc-cols { display: grid; grid-template-columns: 1fr 1fr; gap: 14px; margin-top: 14px; }
@media (max-width: 760px) { .mc-cols { grid-template-columns: 1fr; } }
.mc-card-blk { border: 1px solid #e5dcc8; border-radius: 14px; background: #fffdf8; }
.mc-blk-title { font-size: 15px; color: #5c4a1e; font-weight: 600; letter-spacing: 2px; }
.mc-help { font-size: 12px; color: #b3a684; margin-left: 10px; }
.mc-desc { margin-top: 10px; }
</style>
