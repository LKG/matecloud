<template>
  <div class="page">
    <van-nav-bar title="订单详情" left-arrow @click-left="router.back()" />

    <van-loading v-if="loading" class="load-center" />
    <template v-else-if="order">
      <div class="card st-banner" :class="`banner-${order.status}`">
        <div class="st-name">{{ order.statusText || statusText(order.status) }}</div>
        <div v-if="order.status === 0" class="st-tip">
          {{ remain > 0 ? `请在 ${hint(remain)} 内完成支付, 超时订单自动取消` : '订单即将超时, 请尽快支付' }}
        </div>
        <div v-else-if="order.status === 2 && order.productType === 1" class="st-tip">会员权益已开通, 生效中</div>
        <div v-else-if="order.status === 3 && order.cancelReason" class="st-tip">取消原因: {{ order.cancelReason }}</div>
      </div>

      <div class="card list-card">
        <div v-for="it in order.items" :key="it.id" class="od-item">
          <img v-if="it.coverUrl" :src="it.coverUrl" class="od-img" alt="" />
          <div v-else class="od-img od-img--ph">{{ it.productName[0] }}</div>
          <div class="od-mid">
            <div class="lc-title">{{ it.productName }}</div>
            <div class="od-sub">¥{{ it.price }} × {{ it.quantity }}<span v-if="it.durationDays"> · {{ it.durationDays }} 天</span></div>
          </div>
          <div class="price-red">¥{{ it.subtotal }}</div>
        </div>
      </div>

      <div class="card">
        <div class="blk-title">金额明细</div>
        <van-cell title="商品总额" :value="`¥${order.totalAmount}`" />
        <van-cell title="优惠抵扣" :value="`-¥${order.discountAmount}`" />
        <van-cell title="实付金额" :value="`¥${order.payAmount}`" class="od-pay-cell" />
        <van-cell v-if="order.pointsGift" title="赠送积分" :value="`+${order.pointsGift}`" />
      </div>

      <div class="card">
        <div class="blk-title">订单信息</div>
        <van-cell title="订单编号" :value="order.orderNo" />
        <van-cell title="创建时间" :value="fmtDate(order.createdAt)" />
        <van-cell v-if="order.payAt" title="支付时间" :value="fmtDate(order.payAt)" />
        <van-cell v-if="order.payType" title="支付方式" :value="order.payType" />
        <van-cell v-if="order.finishAt" title="完成时间" :value="fmtDate(order.finishAt)" />
        <van-cell v-if="order.remark" title="备注" :value="order.remark" />
      </div>

      <div v-if="order.status === 0" class="od-actions">
        <van-button block round plain @click="cancel">取消订单</van-button>
        <van-button block round color="#1677ff" :loading="paying" @click="pay">立即支付 ¥{{ order.payAmount }}</van-button>
      </div>
      <div v-else-if="order.status !== 3" class="od-actions">
        <van-button block round plain color="#1677ff" @click="router.replace('/')">再来一单</van-button>
      </div>
    </template>
    <div v-else class="empty-tip">订单不存在</div>

    <AppTabBar />
  </div>
</template>

<script setup lang="ts">
import { onUnmounted, ref } from 'vue'
import { showConfirmDialog, showToast } from 'vant'
import type { ShopOrder } from '@matecloud/core'
import { fmtDate, payRemainSeconds } from '~/utils/fmt'

definePageMeta({ middleware: ['member-auth'] })
useSeoMeta({ title: '订单详情 | 公文库', robots: 'noindex' })

const router = useRouter()
const api = useApi()
const route = useRoute()

const loading = ref(true)
const paying = ref(false)
const order = ref<ShopOrder | null>(null)
const remain = ref(0)
let timer: ReturnType<typeof setInterval> | undefined

function statusText(s: number): string {
  return ['待支付', '已支付', '已完成', '已取消'][s] || ''
}
function hint(sec: number): string {
  const m = Math.floor(sec / 60), s = sec % 60
  return m > 0 ? `${m} 分 ${String(s).padStart(2, '0')} 秒` : `${s} 秒`
}

async function load() {
  loading.value = true
  try { order.value = await api.orderDetail(String(route.params.id)) }
  catch (e: any) { showToast(e?.message || '订单加载失败'); order.value = null }
  finally { loading.value = false }
  startCountdown()
}
onMounted(load)

function startCountdown() {
  clearInterval(timer)
  if (order.value?.status !== 0) return
  remain.value = payRemainSeconds(order.value.expireAt)
  timer = setInterval(() => {
    remain.value = payRemainSeconds(order.value?.expireAt)
    if (remain.value <= 0) { clearInterval(timer); load() }
  }, 1000)
}
onUnmounted(() => clearInterval(timer))

async function pay() {
  if (!order.value) return
  paying.value = true
  try {
    const paid = await api.orderPay(order.value.id)
    showToast(paid.status === 2 ? '支付成功, 会员已开通' : '支付成功')
    order.value = paid
    startCountdown()
  } catch (e: any) { showToast(e?.message || '支付失败') }
  finally { paying.value = false }
}

async function cancel() {
  if (!order.value) return
  try {
    await showConfirmDialog({ title: '取消订单', message: `确定取消订单 ${order.value.orderNo} 吗?` })
    await api.orderCancel(order.value.id)
    showToast('订单已取消')
    await load()
  } catch { /* 用户放弃操作 */ }
}
</script>

<style scoped>
.load-center { display: flex; justify-content: center; padding: 40px 0; }
.st-banner { text-align: center; padding: 22px 14px; }
.st-name { font-size: 20px; font-weight: 800; }
.banner-0 .st-name { color: #ff976a; } .banner-1 .st-name { color: #1989fa; }
.banner-2 .st-name { color: #07c160; } .banner-3 .st-name { color: #969799; }
.st-tip { font-size: 12px; color: var(--app-muted); margin-top: 6px; }
.od-item { display: flex; align-items: center; gap: 10px; }
.od-img { width: 50px; height: 50px; border-radius: 8px; object-fit: cover; flex: none; }
.od-img--ph { display: flex; align-items: center; justify-content: center; background: rgba(22,119,255,0.12); color: #1677ff; font-size: 18px; font-weight: 700; }
.od-mid { flex: 1; min-width: 0; }
.od-sub { font-size: 11px; color: var(--app-muted); margin-top: 2px; }
.blk-title { font-size: 14px; font-weight: 700; color: var(--app-gold-deep); margin: 2px 4px 8px; }
.od-pay-cell :deep(.van-cell__value) { color: #d9363e; font-weight: 700; }
.od-actions { display: flex; gap: 12px; margin-top: 18px; }
</style>
