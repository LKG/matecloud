<template>
  <div class="page">
    <!-- gotab 风: 大时钟 + 农历/星期(仅客户端渲染避免 hydration 偏差) -->
    <ClientOnly><AppClock /></ClientOnly>

    <!-- 顶部会员状态卡 -->
    <div class="card vip-hero">
      <template v-if="isLoggedIn">
        <div class="vh-row">
          <van-image round width="52" height="52" :src="member?.avatar || undefined">
            <template #error>{{ (member?.nickname || name || '会')[0] }}</template>
          </van-image>
          <div class="vh-info">
            <div class="vh-name">{{ member?.nickname || name }}</div>
            <div class="vh-sub">
              <van-tag v-if="member?.isVip === 1" type="warning" round>VIP 至 {{ fmtDate(member?.vipExpireAt, false) }}</van-tag>
              <van-tag v-else plain type="default" round>普通会员</van-tag>
              <span class="vh-points">积分 {{ member?.points ?? 0 }}</span>
            </div>
          </div>
        </div>
      </template>
      <template v-else>
        <div class="vh-guest">
          <div class="vh-title">公文库会员中心</div>
          <div class="vh-desc">开通会员，畅享文档 + AI 权益</div>
          <div class="vh-btns">
            <van-button round color="#1677ff" size="small" @click="navigateTo('/login')">登录</van-button>
            <van-button round plain color="#1677ff" size="small" @click="navigateTo('/register')">免费注册</van-button>
          </div>
        </div>
      </template>
    </div>

    <!-- gotab 风: 月历签到卡(签到日高亮) -->
    <SignInCalendar @signed="loadMember" />

    <!-- 商品类型过滤: 会员套餐 / 虚拟商品 / 实物商品 -->
    <van-tabs v-model:active="activeType" class="shop-tabs" line-width="20px" @change="refresh()">
      <van-tab :name="1" title="会员套餐" />
      <van-tab :name="2" title="虚拟商品" />
      <van-tab :name="3" title="实物商品" />
    </van-tabs>
    <div class="page-title">{{ sectionTitle }}</div>
    <div class="page-sub">{{ sectionSub }}</div>

    <van-loading v-if="pending" class="load-center" />
    <div v-for="p in products" :key="p.id" class="card pkg-card">
      <span v-if="p.tag" class="pkg-tag">{{ p.tag }}</span>
      <div class="pkg-name">{{ p.name }}</div>
      <div class="pkg-sub">
        <span>{{ p.subtitle }}</span>
        <van-tag v-if="p.category" round color="#eef4ff" style="color:#1677ff; padding:1px 7px; flex-shrink:0">{{ p.category }}</van-tag>
      </div>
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
        <van-button size="small" round color="#1677ff" :loading="buying === p.id" @click="quickBuy(p.id)">{{ p.type === 1 ? '立即开通' : '立即购买' }}</van-button>
      </div>
    </div>
    <div v-if="!pending && !products?.length" class="empty-tip">暂无在售商品</div>

    <AppTabBar />
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { showConfirmDialog, showToast } from 'vant'
import { navigateTo } from '#app'
import type { Member, ShopProduct } from '@matecloud/core'
import { fmtDate, parseBenefits } from '~/utils/fmt'

// SSR 拉取公开套餐列表 → 首屏 HTML 含商品内容, 利于收录
const api = useApi()
const { isLoggedIn, name } = useMemberSession()
const activeType = ref(1)
const sectionTitle = computed(() => activeType.value === 1 ? '开通会员' : activeType.value === 2 ? '虚拟商品' : '实物商品')
const sectionSub = computed(() => activeType.value === 1
  ? '选择套餐在线开通，支付后立即生效（当前为模拟支付）'
  : activeType.value === 2 ? '数字内容在线交付，支付后立即生效' : '实物周边预售，下单后客服跟进发货')

// SSR 拉取当前类型商品列表 → 首屏 HTML 含商品内容, 利于收录
const { data: products, pending, refresh } = await useAsyncData('shop-products', () => api.products(activeType.value).catch(() => [] as ShopProduct[]))

useSeoMeta({
  title: '会员商城 - 开通会员畅享文档与 AI 权益 | 公文库',
  description: '公文库会员中心：在线选购会员套餐，畅享文档、AI 权益，领券下单更优惠。',
  ogTitle: '公文库会员中心',
  ogDescription: '在线开通会员，畅享文档 + AI 权益',
})

// ---- 登录态信息(会员接口需鉴权头, 统一客户端拉取) ----
const member = ref<Member | null>(null)

async function loadMember() {
  if (!isLoggedIn.value) { member.value = null; return }
  try { member.value = await api.memberInfo() } catch { /* 会话失效由 api 层清理 */ }
}
onMounted(loadMember)
watch(isLoggedIn, loadMember)

// ---- 模拟下单 + 支付 ----
const buying = ref('')
async function quickBuy(productId: string) {
  if (!requireLogin('/')) return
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
.pkg-sub { display: flex; align-items: center; gap: 8px; }
.shop-tabs { margin: 14px 0 4px; border-radius: 10px; overflow: hidden; }
.vip-hero { padding: 16px; }
.vh-row { display: flex; align-items: center; gap: 12px; }
.vh-info { flex: 1; min-width: 0; }
.vh-name { font-size: 16px; font-weight: 700; color: rgba(0,0,0,0.88); }
.vh-sub { display: flex; align-items: center; gap: 8px; margin-top: 4px; }
.vh-points { font-size: 12px; color: rgba(0,0,0,0.6); }
.vh-guest { text-align: center; padding: 8px 0; }
.vh-title { font-size: 18px; font-weight: 700; color: rgba(0,0,0,0.88); letter-spacing: 2px; }
.vh-desc { font-size: 12px; color: rgba(0,0,0,0.6); margin: 6px 0 12px; }
.vh-btns { display: flex; justify-content: center; gap: 12px; }
.load-center { display: flex; justify-content: center; padding: 30px 0; }
</style>
