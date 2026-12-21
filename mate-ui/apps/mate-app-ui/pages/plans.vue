<template>
  <div class="page">
    <van-nav-bar title="会员套餐" left-arrow @click-left="router.back()" />

    <!-- 顶部深色横幅: 当前会员状态 / 未登录推介 -->
    <div class="card card--dark plan-hero">
      <template v-if="isLoggedIn && member">
        <div class="ph-title">{{ member.nickname || '会员' }}</div>
        <div class="ph-sub">
          <template v-if="member.isVip === 1">VIP 有效期至 {{ fmtDate(member.vipExpireAt, false) }}，续费自动顺延</template>
          <template v-else>当前为普通会员，开通套餐畅享文档 + AI 权益</template>
        </div>
      </template>
      <template v-else>
        <div class="ph-title">公文库会员套餐</div>
        <div class="ph-sub">在线开通会员，畅享文档 + AI 权益，支付后立即生效</div>
      </template>
    </div>

    <div class="page-title">选择套餐</div>
    <div class="page-sub">虚拟交付 · 到期可续费（当前为模拟支付）</div>

    <van-loading v-if="pending" class="load-center" />
    <div v-for="p in plans" :key="p.id" class="card pkg-card">
      <span v-if="p.tag" class="pkg-tag">{{ p.tag }}</span>
      <div class="pkg-name">{{ p.name }}</div>
      <div class="pkg-sub">{{ p.subtitle }}</div>
      <div class="pkg-price-row">
        <span class="pkg-price"><small>¥</small>{{ p.price }}</span>
        <s v-if="p.originalPrice" class="pkg-origin">¥{{ p.originalPrice }}</s>
        <span v-if="p.durationDays" class="pkg-days">{{ p.durationDays }} 天</span>
        <span v-if="p.pointsGift" class="pkg-days">赠 {{ p.pointsGift }} 积分</span>
      </div>
      <div class="benefit-row">
        <span v-for="b in parseBenefits(p.benefits)" :key="b" class="benefit-chip">{{ b }}</span>
      </div>
      <div class="pkg-actions">
        <van-button size="small" round plain color="#1677ff" @click="navigateTo(`/product/${p.id}`)">详情</van-button>
        <van-button size="small" round color="#1677ff" :loading="buying === p.id" @click="quickBuy(p.id)">
          {{ isVip ? '立即续费' : '立即开通' }}
        </van-button>
      </div>
    </div>
    <div v-if="!pending && !plans?.length" class="empty-tip">暂无在售套餐</div>

    <AppTabBar />
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { showConfirmDialog, showToast } from 'vant'
import { navigateTo } from '#app'
import type { Member, ShopProduct } from '@matecloud/core'
import { fmtDate, parseBenefits } from '~/utils/fmt'

// SEO: 套餐页公开可收录, SSR 拉取 type=1 列表进首屏 HTML
const router = useRouter()
const api = useApi()
const { isLoggedIn } = useMemberSession()

const { data: plans, pending } = await useAsyncData('shop-plans', () => api.products(1).catch(() => [] as ShopProduct[]))

useSeoMeta({
  title: '会员套餐 - 开通会员畅享文档与 AI 权益 | 公文库',
  description: '公文库会员套餐：月卡/季卡/年卡在线开通，畅享文档检索、AI 助手等权益，领券下单更优惠。',
  ogTitle: '公文库会员套餐',
  ogDescription: '在线开通会员，畅享文档 + AI 权益',
})

// ---- 会员状态(需鉴权头, 客户端拉取) ----
const member = ref<Member | null>(null)
const isVip = computed(() => member.value?.isVip === 1)

async function loadMember() {
  if (!isLoggedIn.value) { member.value = null; return }
  try { member.value = await api.memberInfo() } catch { /* 会话失效由 api 层清理 */ }
}
onMounted(loadMember)
watch(isLoggedIn, loadMember)

// ---- 模拟下单 + 支付(开通/续费) ----
const buying = ref('')
async function quickBuy(productId: string) {
  if (!requireLogin('/plans')) return
  buying.value = productId
  try {
    const order = await api.orderCreate({ items: [{ productId, quantity: 1 }] })
    await showConfirmDialog({
      title: '确认支付',
      message: `订单号 ${order.orderNo}\n应付 ¥${order.payAmount}（模拟支付，点击确认后即完成开通）`,
      confirmButtonText: '立即支付',
    })
    const paid = await api.orderPay(order.orderId)
    showToast(paid.status === 2 ? '支付成功，会员已开通' : '支付成功')
    loadMember()
  } catch (e: any) {
    if (e !== 'cancel' && e?.message) showToast(e.message)
  } finally { buying.value = '' }
}
</script>

<style scoped>
.plan-hero { padding: 18px 16px; }
.ph-title { font-size: 17px; font-weight: 700; }
.ph-sub { font-size: 12px; color: rgba(255, 255, 255, 0.65); margin-top: 5px; }
.load-center { display: flex; justify-content: center; padding: 30px 0; }
</style>
