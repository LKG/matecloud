<template>
  <div class="page">
    <van-loading v-if="loading" class="load-center" />
    <template v-else-if="member">
      <div class="card profile-card">
        <van-image round width="56" height="56" :src="member.avatar || undefined">
          <template #error>{{ (member.nickname || member.username || '会')[0] }}</template>
        </van-image>
        <div class="pf-info">
          <div class="pf-name">{{ member.nickname || member.username || '会员' }}</div>
          <div class="pf-sub">账号 {{ maskAccount(member.username) }}</div>
        </div>
      </div>

      <!-- 会员套餐抽取成独立金色横幅: 等级星级 + VIP 状态 + 开通/续费入口 -->
      <div class="card vip-banner" @click="navigateTo('/plans')">
        <div class="vb-row">
          <span class="vb-level">{{ member.levelName || '普通会员' }}</span>
          <van-rate
            :model-value="levelStars" readonly allow-half :size="14" :count="levelMax"
            color="#8b5a12" void-color="rgba(139,90,18,0.22)"
          />
          <span class="vb-flex"></span>
          <van-button size="mini" round class="vb-btn">{{ member.isVip === 1 ? '立即续费' : '去开通' }}</van-button>
        </div>
        <div class="vb-sub">
          <template v-if="member.isVip === 1">VIP 有效期至 {{ fmtDate(member.vipExpireAt, false) }}</template>
          <template v-else>尚未开通会员，畅享文档 + AI 权益</template>
          <span class="vb-dot">·</span>
          <span>成长值 {{ member.growth ?? 0 }}</span>
          <template v-if="nextLevel"> <span class="vb-dot">·</span> <span>再得 {{ nextLevel.growthThreshold - (member.growth ?? 0) }} 升{{ nextLevel.name }}</span> </template>
        </div>
      </div>

      <div class="card stat-row">
        <div class="stat"><b>{{ member.points ?? 0 }}</b><span>积分</span></div>
        <div class="stat" @click="navigateTo('/product/sp_virtual_makeup_card')"><b>{{ member.makeupCards ?? 0 }}</b><span>补签卡</span></div>
        <div class="stat"><b>{{ member.continuousSignDays ?? 0 }}</b><span>连续签到</span></div>
        <div class="stat"><b>{{ member.totalSignDays ?? 0 }}</b><span>累计签到</span></div>
      </div>

      <!-- 收敛入口: 套餐/订单/优惠券/挂历/资料/密码统一从个人中心进 -->
      <div class="card entry-card">
        <van-cell title="会员套餐" icon="diamond-o" is-link @click="navigateTo('/plans')" />
        <van-cell title="我的订单" icon="orders-o" is-link @click="navigateTo('/orders')" />
        <van-cell title="优惠券包" icon="coupon-o" is-link @click="navigateTo('/coupons')" />
        <van-cell title="公共挂历" icon="calendar-o" is-link @click="navigateTo('/calendar')" />
        <van-cell title="基础信息" icon="contact" is-link @click="navigateTo('/profile')" />
        <van-cell title="修改密码" icon="lock" is-link @click="navigateTo('/password')" />
        <van-cell title="账号信息" icon="info-o" is-link @click="navigateTo('/account')" />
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
import { ref, computed } from 'vue'
import { showToast } from 'vant'
import { navigateTo } from '#app'
import type { Member, MemberLevel } from '@matecloud/core'
import { fmtDate, maskAccount } from '~/utils/fmt'

definePageMeta({ middleware: ['member-auth'] })
useSeoMeta({ title: '个人中心 | 公文库', robots: 'noindex' })

const router = useRouter()
const api = useApi()
const { clear } = useMemberSession()

const loading = ref(true)
const member = ref<Member | null>(null)

// 等级体系(公开配置): levelId → levelNo 星级, 下一级成长值进度
const levels = ref<MemberLevel[]>([])
const levelStars = computed(() => levels.value.find((l) => l.id === member.value?.levelId)?.levelNo ?? 1)
const levelMax = computed(() => Math.max(levels.value.length || 5, 5))
const nextLevel = computed(() => {
  const growth = member.value?.growth ?? 0
  return [...levels.value].sort((a, b) => a.levelNo - b.levelNo).find((l) => l.growthThreshold > growth)
})

async function load() {
  loading.value = true
  try {
    member.value = await api.memberInfo()
  } catch (e: any) { showToast(e?.message || '加载失败') }
  finally { loading.value = false }
}
onMounted(() => {
  load()
  api.memberLevels().then((ls) => { levels.value = ls }).catch(() => { /* 降级: 星级按默认 1 颗展示 */ })
})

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
.logout-row { margin-top: 18px; }

/* 金色横幅会员卡: 等级星级 + VIP 状态 + 开通/续费 */
.vip-banner {
  background: linear-gradient(135deg, #f9edcd 0%, #f0d9a8 55%, #e6c685 100%);
  border-color: rgba(255, 255, 255, 0.6);
  color: #6b4a12;
}
.vb-row { display: flex; align-items: center; gap: 10px; }
.vb-level { font-size: 16px; font-weight: 800; letter-spacing: 1px; }
.vb-flex { flex: 1; }
.vb-btn { background: #6b4a12 !important; color: #f9edcd !important; border: none; padding: 0 14px; }
.vb-sub { font-size: 12px; color: rgba(107, 74, 18, 0.75); margin-top: 8px; }
.vb-dot { margin: 0 4px; opacity: 0.6; }
</style>
