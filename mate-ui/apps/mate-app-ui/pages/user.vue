<template>
  <div class="page">
    <van-nav-bar title="个人中心" />

    <van-loading v-if="loading" class="load-center" />
    <template v-else-if="member">
      <div class="card profile-card">
        <van-image round width="56" height="56" :src="member.avatar || undefined">
          <template #error>{{ (member.nickname || member.username || '会')[0] }}</template>
        </van-image>
        <div class="pf-info">
          <div class="pf-name">{{ member.nickname || member.username || '会员' }}</div>
          <div class="pf-sub">账号 {{ maskAccount(member.username) }} · NO.{{ member.memberNo || '-' }}</div>
        </div>
        <van-tag v-if="member.isVip === 1" type="warning" round>VIP 至 {{ fmtDate(member.vipExpireAt, false) }}</van-tag>
        <van-tag v-else plain round>去开通</van-tag>
      </div>

      <div class="card stat-row">
        <div class="stat"><b>{{ member.points ?? 0 }}</b><span>积分</span></div>
        <div class="stat"><b>{{ member.growth ?? 0 }}</b><span>成长值</span></div>
        <div class="stat"><b>{{ member.continuousSignDays ?? 0 }}</b><span>连续签到</span></div>
        <div class="stat"><b>{{ member.totalSignDays ?? 0 }}</b><span>累计签到</span></div>
      </div>

      <!-- 收敛入口: 订单/优惠券/挂历统一从个人中心进 -->
      <div class="card entry-card">
        <van-cell title="我的订单" icon="orders-o" is-link @click="navigateTo('/orders')" />
        <van-cell title="优惠券包" icon="coupon-o" is-link @click="navigateTo('/coupons')" />
        <van-cell title="公共挂历" icon="calendar-o" is-link @click="navigateTo('/calendar')" />
      </div>

      <div class="card">
        <div class="blk-title">基础资料</div>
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

      <div class="card">
        <div class="blk-title">修改密码</div>
        <van-form @submit="savePassword">
          <van-cell-group inset>
            <van-field v-model="pwd.oldPassword" type="password" label="当前密码" />
            <van-field v-model="pwd.newPassword" type="password" label="新密码" placeholder="6-20 位" />
            <van-field v-model="pwd.confirmPassword" type="password" label="确认新密码" />
          </van-cell-group>
          <div class="blk-btn"><van-button block round plain color="#1677ff" native-type="submit" :loading="savingPwd">修改密码</van-button></div>
        </van-form>
      </div>

      <div class="card">
        <van-cell title="手机号" :value="maskMobile(member.mobile)" />
        <van-cell title="注册渠道" :value="member.channel || member.registerSource || '-'" />
        <van-cell title="推荐人" :value="member.referee || '-'" />
        <van-cell title="上次登录" :value="fmtDate(member.lastLoginAt)" />
      </div>

      <div class="logout-row">
        <van-button block round plain color="#ee0a24" @click="doLogout">退出登录</van-button>
      </div>
    </template>

    <div v-else class="empty-tip">请先登录</div>
    <AppTabBar />
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { showToast } from 'vant'
import { navigateTo } from '#app'
import type { Member } from '@matecloud/core'
import { fmtDate, maskAccount, maskMobile } from '~/utils/fmt'

definePageMeta({ middleware: ['member-auth'] })
useSeoMeta({ title: '个人中心 | 公文库', robots: 'noindex' })

const router = useRouter()
const api = useApi()
const { clear } = useMemberSession()

const loading = ref(true)
const member = ref<Member | null>(null)
const profile = reactive({ nickname: '', email: '', qq: '', birthday: '', avatar: '' })
const pwd = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })
const saving = ref(false)
const savingPwd = ref(false)

async function load() {
  loading.value = true
  try {
    member.value = await api.memberInfo()
    const m = member.value!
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
    member.value = await api.memberUpdateProfile({ ...profile })
    showToast('资料已更新')
  } catch (e: any) { showToast(e?.message || '保存失败') }
  finally { saving.value = false }
}

async function savePassword() {
  if (pwd.newPassword.length < 6 || pwd.newPassword.length > 20) { showToast('新密码长度 6-20 位'); return }
  if (pwd.newPassword !== pwd.confirmPassword) { showToast('两次输入的新密码不一致'); return }
  savingPwd.value = true
  try {
    await api.memberChangePassword(pwd.oldPassword, pwd.newPassword)
    pwd.oldPassword = pwd.newPassword = pwd.confirmPassword = ''
    showToast('密码修改成功')
  } catch (e: any) { showToast(e?.message || '修改失败') }
  finally { savingPwd.value = false }
}

async function doLogout() {
  try { await api.memberLogout() } catch { /* 会话已失效也继续本地清理 */ }
  clear()
  router.replace('/login')
}
</script>

<style scoped>
.load-center { display: flex; justify-content: center; padding: 40px 0; }
.profile-card { display: flex; align-items: center; gap: 12px; }
.pf-info { flex: 1; min-width: 0; }
.pf-name { font-size: 17px; font-weight: 700; color: rgba(0,0,0,0.88); }
.pf-sub { font-size: 11px; color: rgba(0,0,0,0.6); margin-top: 3px; }
.stat-row { display: flex; justify-content: space-around; }
.stat { display: flex; flex-direction: column; align-items: center; }
.stat b { font-size: 20px; color: #1677ff; }
.stat span { font-size: 11px; color: rgba(0,0,0,0.6); margin-top: 2px; }
.entry-card { padding: 4px 0; overflow: hidden; }
.entry-card :deep(.van-cell) { background: transparent; }
.blk-title { font-size: 14px; font-weight: 700; color: rgba(0,0,0,0.88); margin: 2px 4px 10px; }
.blk-btn { margin: 14px 14px 4px; }
.logout-row { margin-top: 18px; }
</style>
