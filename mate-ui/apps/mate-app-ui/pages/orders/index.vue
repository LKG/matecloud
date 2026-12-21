<template>
  <div class="page">
    <van-nav-bar title="我的订单" left-arrow @click-left="router.back()" />

    <van-tabs v-model:active="status" sticky color="#1677ff" title-active-color="rgba(0,0,0,0.88)" @change="load">
      <van-tab title="全部" name="all" />
      <van-tab title="待支付" name="0" />
      <van-tab title="已支付" name="1" />
      <van-tab title="已完成" name="2" />
      <van-tab title="已取消" name="3" />
    </van-tabs>

    <van-loading v-if="loading" class="load-center" />
    <template v-else>
      <div v-if="!orders.length" class="empty-tip">暂无相关订单</div>
      <div
        v-for="o in orders" :key="o.id"
        class="card list-card order-card"
        @click="router.push(`/orders/${o.id}`)"
      >
        <div class="lc-head">
          <span>{{ o.orderNo }}</span>
          <span :class="`st-${o.status}`">{{ o.statusText || statusText(o.status) }}</span>
        </div>
        <div v-for="it in o.items" :key="it.id" class="oc-item">
          <img v-if="it.coverUrl" :src="it.coverUrl" class="oc-img" alt="" />
          <div v-else class="oc-img oc-img--ph">{{ it.productName[0] }}</div>
          <div class="oc-mid">
            <div class="lc-title">{{ it.productName }}</div>
            <div class="oc-sub">¥{{ it.price }} × {{ it.quantity }}<span v-if="it.durationDays"> · {{ it.durationDays }} 天</span></div>
          </div>
          <div class="price-red">¥{{ it.subtotal }}</div>
        </div>
        <div class="lc-foot">
          <span class="oc-total">实付 <b>¥{{ o.payAmount }}</b></span>
          <template v-if="o.status === 0">
            <van-button round size="small" plain @click.stop="cancel(o)">取消</van-button>
            <van-button round size="small" color="#1677ff" :loading="paying === o.id" @click.stop="pay(o)">去支付</van-button>
          </template>
          <van-button v-else round size="small" plain @click.stop="router.push(`/orders/${o.id}`)">查看详情</van-button>
        </div>
      </div>
    </template>

    <AppTabBar />
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { showConfirmDialog, showToast } from 'vant'
import type { ShopOrder } from '@matecloud/core'

definePageMeta({ middleware: ['member-auth'] })
useSeoMeta({ title: '我的订单 | 公文库', robots: 'noindex' })

const router = useRouter()
const api = useApi()

const status = ref('all')
const loading = ref(true)
const orders = ref<ShopOrder[]>([])
const paying = ref('')

function statusText(s: number): string {
  return ['待支付', '已支付', '已完成', '已取消'][s] || ''
}

async function load() {
  loading.value = true
  try { orders.value = await api.orderMine(status.value === 'all' ? undefined : Number(status.value)) }
  catch (e: any) { showToast(e?.message || '订单加载失败') }
  finally { loading.value = false }
}
onMounted(load)

async function pay(o: ShopOrder) {
  paying.value = o.id
  try {
    const paid = await api.orderPay(o.id)
    showToast(paid.status === 2 ? '支付成功, 会员已开通' : '支付成功')
    await load()
  } catch (e: any) { showToast(e?.message || '支付失败') }
  finally { paying.value = '' }
}

async function cancel(o: ShopOrder) {
  try {
    await showConfirmDialog({ title: '取消订单', message: `确定取消订单 ${o.orderNo} 吗?` })
    await api.orderCancel(o.id)
    showToast('订单已取消')
    await load()
  } catch { /* 用户取消对话框 */ }
}
</script>

<style scoped>
.load-center { display: flex; justify-content: center; padding: 40px 0; }
.order-card { cursor: pointer; }
.oc-item { display: flex; align-items: center; gap: 10px; }
.oc-img { width: 46px; height: 46px; border-radius: 8px; object-fit: cover; flex: none; }
.oc-img--ph { display: flex; align-items: center; justify-content: center; background: rgba(22,119,255,0.12); color: #1677ff; font-size: 17px; font-weight: 700; }
.oc-mid { flex: 1; min-width: 0; }
.oc-sub { font-size: 11px; color: var(--app-muted); margin-top: 2px; }
.oc-total { margin-right: auto; font-size: 12px; color: #646566; }
.oc-total b { color: #d9363e; font-size: 15px; }
</style>
