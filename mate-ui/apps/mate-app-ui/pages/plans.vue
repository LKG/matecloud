<template>
  <div class="page plans-page">
    <van-nav-bar title="会员中心" left-arrow @click-left="router.back()" />

    <!-- 橙色促销横幅(CSDN 会员风) + 活动倒计时 -->
    <div class="promo-banner">
      <div class="pb-left">
        <span class="pb-badge">会员日</span>
        <span class="pb-title">开通套餐 · 畅享文档 + AI 权益</span>
      </div>
      <div class="pb-right">
        <div class="pb-status">
          <template v-if="isVip">VIP 至 {{ fmtDate(member?.vipExpireAt, false) }}</template>
          <template v-else>暂未开通</template>
        </div>
        <div v-if="countdown" class="pb-countdown">
          <van-icon name="clock-o" /> 距结束 {{ countdown }}
        </div>
      </div>
    </div>

    <!-- 套餐小卡横滑: 同时可见多张, 不自动滚动, 点选高亮 -->
    <van-loading v-if="pending" class="load-center" />
    <template v-else-if="plans?.length">
      <div class="plan-rail">
        <div
          v-for="p in plans" :key="p.id"
          class="plan-card" :class="{ 'plan-card--on': p.id === current?.id }"
          @click="select(p)"
        >
          <span v-if="p.tag" class="pc-badge">{{ p.tag }}</span>
          <div class="pc-name">{{ p.name }}</div>
          <div class="pc-price">
            <small>¥</small><b>{{ p.price }}</b>
            <span class="pc-unit">{{ unitText(p.durationDays) }}</span>
          </div>
          <div v-if="p.originalPrice" class="pc-origin">¥{{ p.originalPrice }}</div>
          <div class="pc-chips">
            <span v-for="b in parseBenefits(p.benefits).slice(0, 2)" :key="b" class="pc-chip">{{ b }}</span>
            <span v-if="parseBenefits(p.benefits).length > 2" class="pc-chip pc-chip--more">
              +{{ parseBenefits(p.benefits).length - 2 }}项
            </span>
          </div>
          <div v-if="p.pointsGift" class="pc-gift">赠 {{ p.pointsGift }} 积分</div>
        </div>
      </div>

      <!-- 券提示行: 有可用券时展示自动选中的券(点击可 用/不用 切换), 否则跳券中心 -->
      <div v-if="bestCoupon" class="coupon-hint coupon-hint--on" @click="useCoupon = !useCoupon">
        <span class="ch-tag">券</span>
        <span class="ch-text">
          已自动选最优券「{{ bestCoupon.name }}」立减 ¥{{ bestCoupon.trialDiscount }}
          <template v-if="bestCoupon.expireAt"> · {{ fmtDate(bestCoupon.expireAt, false) }}到期</template>
        </span>
        <van-icon :name="useCoupon ? 'success' : 'circle'" class="ch-ck" />
      </div>
      <div v-else class="coupon-hint" @click="navigateTo('/coupons')">
        <span class="ch-tag">券</span>
        <span class="ch-text">会员专享优惠券 · 领券下单立减</span>
        <van-icon name="arrow" class="ch-arr" />
      </div>

      <!-- 底部固定开通栏(替代 tabbar) -->
      <div class="pay-bar">
        <div class="pay-info">
          <div class="pay-amount">
            合计 <b>¥{{ payAmount }}</b>
            <span v-if="couponOff > 0" class="pay-origin">¥{{ current?.price }} <s>券已减 ¥{{ couponOff }}</s></span>
          </div>
          <div class="pay-discount">{{ current?.name || '' }}{{ isVip ? ' · 续费自动顺延' : ' · 支付后立即生效' }}</div>
        </div>
        <van-button round color="#ff6a00" class="pay-btn" :loading="buying" @click="quickBuy()">
          {{ isVip ? '立即续费' : '立即开通' }}
        </van-button>
      </div>
    </template>
    <div v-else class="empty-tip">暂无在售套餐</div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch, onMounted, onUnmounted } from 'vue'
import { showConfirmDialog, showToast } from 'vant'
import { navigateTo } from '#app'
import type { Member, ShopCheckoutCoupon, ShopProduct } from '@matecloud/core'
import { fmtDate, parseBenefits } from '~/utils/fmt'

// SEO: 会员中心页公开可收录, SSR 拉取 type=1 列表进首屏 HTML
const router = useRouter()
const api = useApi()
const { isLoggedIn } = useMemberSession()

const { data: plans, pending } = await useAsyncData('shop-plans', () => api.products(1).catch(() => [] as ShopProduct[]))

useSeoMeta({
  title: '会员中心 - 开通会员畅享文档与 AI 权益 | 公文库',
  description: '公文库会员中心：套餐在线选购，自动匹配可用优惠券，限时活动倒计时，月卡/季卡/年卡畅享文档检索、AI 助手等权益。',
  ogTitle: '公文库会员中心',
  ogDescription: '在线开通会员，畅享文档 + AI 权益',
})

// ---- 选中套餐(默认主推卡: 角标为"推荐"的优先, 其次任意带角标卡, 无则第一张; 角标文案后台可配) ----
const current = ref<ShopProduct | null>(null)
onMounted(() => {
  const list = plans.value ?? []
  const hot = list.find((p) => p.tag === '推荐') ?? list.find((p) => p.tag) ?? list[0]
  if (hot) current.value = hot
})
function select(p: ShopProduct) { current.value = p }
function unitText(days?: number): string {
  if (!days) return ''
  if (days >= 365) return '/年'
  if (days >= 90) return '/季'
  if (days >= 28) return '/月'
  return `/${days}天`
}

// ---- 会员日倒计时: 距今日 24:00 (仅客户端计时, SSR 无 hydrate 抖动) ----
const countdown = ref('')
let timer: ReturnType<typeof setInterval> | null = null
function tick() {
  const end = new Date(); end.setHours(24, 0, 0, 0)
  const s = Math.max(0, Math.floor((end.getTime() - Date.now()) / 1000))
  const h = String(Math.floor(s / 3600)).padStart(2, '0')
  const m = String(Math.floor((s % 3600) / 60)).padStart(2, '0')
  const ss = String(s % 60).padStart(2, '0')
  countdown.value = `${h}:${m}:${ss}`
}
onMounted(() => {
  tick()
  timer = setInterval(tick, 1000)
})
onUnmounted(() => { if (timer) clearInterval(timer) })

// ---- 会员状态(需鉴权头, 客户端拉取) ----
const member = ref<Member | null>(null)
const isVip = computed(() => member.value?.isVip === 1)

async function loadMember() {
  if (!isLoggedIn.value) { member.value = null; return }
  try { member.value = await api.memberInfo() } catch { /* 会话失效由 api 层清理 */ }
}
onMounted(loadMember)
watch(isLoggedIn, loadMember)

// ---- 优惠券: 选中套餐变化 → 试算券包, 自动选 trialDiscount 最大的一张 ----
const bestCoupon = ref<ShopCheckoutCoupon | null>(null)
const useCoupon = ref(true)
let couponSeq = 0
async function loadCoupons() {
  const p = current.value
  const seq = ++couponSeq
  bestCoupon.value = null
  useCoupon.value = true
  if (!p || !isLoggedIn.value) return
  try {
    const list = await api.orderCheckoutCoupons(Number(p.price), [p.id])
    if (seq !== couponSeq) return   // 快速切卡时丢弃过期结果
    const usable = (list || []).filter(c => Number(c.trialDiscount) > 0)
    bestCoupon.value = usable.sort((a, b) => Number(b.trialDiscount) - Number(a.trialDiscount))[0] ?? null
  } catch { bestCoupon.value = null }
}
watch([current, isLoggedIn], loadCoupons, { immediate: true })

// 实付 = 套餐价 - 券抵扣(未勾选券则原价)
const couponOff = computed(() => (useCoupon.value && bestCoupon.value ? Number(bestCoupon.value.trialDiscount) : 0))
const payAmount = computed(() => {
  const price = Number(current.value?.price ?? 0)
  return Math.max(0, price - couponOff.value).toFixed(2)
})

// ---- 模拟下单 + 支付(开通/续费, 自动携带选中的券) ----
const buying = ref(false)
async function quickBuy() {
  const p = current.value
  if (!p) return
  if (!requireLogin('/plans')) return
  buying.value = true
  try {
    const body: any = { items: [{ productId: p.id, quantity: 1 }] }
    if (couponOff.value > 0 && bestCoupon.value) body.memberCouponId = bestCoupon.value.memberCouponId
    const order = await api.orderCreate(body)
    await showConfirmDialog({
      title: '确认支付',
      message: `订单号 ${order.orderNo}\n${p.name}\n应付 ¥${order.payAmount}${couponOff.value > 0 ? `（已用券减 ¥${couponOff.value}）` : ''}（模拟支付，点击确认后即完成开通）`,
      confirmButtonText: '立即支付',
    })
    const paid = await api.orderPay(order.orderId)
    showToast(paid.status === 2 ? '支付成功，会员已开通' : '支付成功')
    loadMember()
    loadCoupons()
  } catch (e: any) {
    if (e !== 'cancel' && e?.message) showToast(e.message)
  } finally { buying.value = false }
}
</script>

<style scoped>
.plans-page { padding-bottom: 96px; }

/* 橙色促销横幅 */
.promo-banner {
  display: flex; align-items: center; justify-content: space-between; gap: 10px;
  background: linear-gradient(100deg, #ff8b3d, #ff6a00);
  border-radius: var(--app-radius, 16px);
  padding: 14px 16px; margin-bottom: 14px; color: #fff;
  box-shadow: 0 6px 16px rgba(255, 106, 0, 0.25);
}
.pb-left { display: flex; align-items: center; gap: 8px; min-width: 0; flex: 1; }
.pb-badge {
  flex: none; font-size: 11px; font-weight: 700; color: #ff6a00;
  background: #fff; border-radius: 6px; padding: 2px 7px;
}
.pb-title { font-size: 15px; font-weight: 700; letter-spacing: 1px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.pb-right { flex: none; text-align: right; }
.pb-status { font-size: 11px; opacity: 0.9; }
.pb-countdown {
  margin-top: 4px; font-size: 12px; font-weight: 700;
  font-variant-numeric: tabular-nums; letter-spacing: 0.5px;
  display: inline-flex; align-items: center; gap: 4px;
  background: rgba(0, 0, 0, 0.16); border-radius: 999px; padding: 2px 9px;
}

/* 套餐小卡横滑轨: 一屏可见 2~3 张, 首尾留边自然露边 */
.plan-rail {
  display: flex; gap: 10px; overflow-x: auto;
  padding: 4px 16px 10px; margin: 0 -16px;
  scroll-snap-type: x proximity; scrollbar-width: none;
}
.plan-rail::-webkit-scrollbar { display: none; }
.plan-card {
  position: relative; flex: 0 0 148px; scroll-snap-align: center;
  min-height: 176px; background: #fff;
  border: 1.5px solid rgba(0, 0, 0, 0.05); border-radius: 14px;
  padding: 16px 12px 12px; box-sizing: border-box;
  display: flex; flex-direction: column; cursor: pointer;
}
.plan-card--on { border-color: #ff6a00; box-shadow: 0 4px 14px rgba(255, 106, 0, 0.18); }
.pc-badge {
  position: absolute; top: 0; left: 0;
  background: linear-gradient(120deg, #ff8b3d, #ff6a00); color: #fff;
  font-size: 10px; padding: 2px 8px; border-radius: 12px 0 12px 0;
}
.pc-name { font-size: 14px; font-weight: 800; color: rgba(0, 0, 0, 0.88); }
.pc-price { margin-top: 8px; color: #ff4d1f; font-weight: 800; }
.pc-price small { font-size: 12px; }
.pc-price b { font-size: 26px; font-variant-numeric: tabular-nums; }
.pc-unit { font-size: 11px; color: rgba(0, 0, 0, 0.5); font-weight: 400; }
.pc-origin { font-size: 11px; color: rgba(0, 0, 0, 0.35); text-decoration: line-through; }
.pc-chips { display: flex; flex-wrap: wrap; gap: 4px; margin-top: 8px; }
.pc-chip {
  font-size: 10px; color: #b25a1b; background: #fff5ec;
  border: 1px solid #ffd9bd; border-radius: 999px; padding: 1px 7px;
  max-width: 100%; white-space: nowrap; overflow: hidden; text-overflow: ellipsis;
}
.pc-chip--more { color: rgba(0, 0, 0, 0.45); background: #f7f7f7; border-color: #ececec; }
.pc-gift { font-size: 10px; color: #ff6a00; margin-top: auto; padding-top: 6px; }

/* 券提示行 */
.coupon-hint {
  display: flex; align-items: center; gap: 8px;
  background: #fff7f0; border: 1px solid #ffe3c8; border-radius: 12px;
  padding: 10px 12px; margin: 14px 2px;
}
.coupon-hint--on { border-color: #ffb273; }
.ch-tag {
  flex: none; width: 22px; height: 22px; border-radius: 6px;
  background: #ff6a00; color: #fff; font-size: 12px; font-weight: 700;
  display: flex; align-items: center; justify-content: center;
}
.ch-text { flex: 1; font-size: 12px; color: #b25a1b; }
.ch-arr { font-size: 12px; color: #b25a1b; }
.ch-ck { font-size: 16px; color: #ff6a00; flex: none; }

/* 底部固定开通栏 */
.pay-bar {
  position: fixed; left: 0; right: 0; bottom: 0; z-index: 10;
  display: flex; align-items: center; gap: 12px;
  background: rgba(255, 255, 255, 0.92);
  backdrop-filter: blur(20px); -webkit-backdrop-filter: blur(20px);
  border-top: 1px solid rgba(0, 0, 0, 0.05);
  padding: 10px 16px calc(10px + env(safe-area-inset-bottom));
  max-width: 720px; margin: 0 auto;
}
.pay-info { flex: 1; min-width: 0; }
.pay-amount { font-size: 13px; color: rgba(0, 0, 0, 0.6); }
.pay-amount b { color: #ff4d1f; font-size: 24px; font-weight: 800; }
.pay-origin { font-size: 11px; color: rgba(0, 0, 0, 0.4); margin-left: 6px; }
.pay-discount { font-size: 11px; color: rgba(0, 0, 0, 0.45); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.pay-btn { flex: none; min-width: 128px; }

.load-center { display: flex; justify-content: center; padding: 30px 0; }
</style>
