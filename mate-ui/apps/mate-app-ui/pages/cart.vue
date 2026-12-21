<template>
  <div class="page">
    <van-nav-bar title="购物车" />

    <van-loading v-if="loading" class="load-center" />
    <template v-else-if="rows.length">
      <van-swipe-cell v-for="row in rows" :key="row.cartId">
        <div class="card cart-row" :class="{ 'coupon-disabled': !row.valid }">
          <van-checkbox
            :model-value="row.selected === 1"
            :disabled="!row.valid"
            checked-color="#1677ff"
            @click="toggleSelect(row)"
          />
          <img v-if="row.coverUrl" :src="row.coverUrl" class="cart-img" alt="" @click="router.push(`/product/${row.productId}`)" />
          <div v-else class="cart-img cart-img--ph">{{ row.productName[0] }}</div>
          <div class="cart-mid">
            <div class="lc-title">{{ row.productName }}</div>
            <div v-if="!row.valid" class="cart-invalid">商品已下架</div>
            <div class="pkg-price-row">
              <span class="price-red">¥{{ row.price }}</span>
              <span v-if="row.productType === 1" class="pkg-days">会员套餐</span>
            </div>
          </div>
          <div class="cart-right">
            <van-stepper
              :model-value="row.quantity"
              min="1"
              max="99"
              :disabled="!row.valid"
              theme="round"
              button-size="22"
              @change="(v: number | string) => setQuantity(row, Number(v))"
            />
          </div>
        </div>
        <template #right>
          <van-button square type="danger" text="删除" class="swipe-del" @click="removeRow(row)" />
        </template>
      </van-swipe-cell>

      <div class="submit-bar">
        <van-checkbox :model-value="allSelected" checked-color="#1677ff" @click="toggleAll">全选</van-checkbox>
        <div class="submit-total">合计: <b>¥{{ totalAmount.toFixed(2) }}</b></div>
        <van-button round color="#1677ff" :disabled="!selectedRows.length" :loading="submitting" @click="openCheckout">
          结算({{ selectedRows.length }})
        </van-button>
      </div>
    </template>
    <van-empty v-else description="购物车还是空的">
      <van-button round color="#1677ff" @click="router.replace('/')">去逛会员商城</van-button>
    </van-empty>

    <!-- 结算: 可用券试算 + 下单 -->
    <van-dialog
      v-model:show="showCheckout"
      title="确认订单"
      show-cancel-button
      confirm-button-text="提交订单"
      :confirm-button-loading="submitting"
      @confirm="submitOrder"
    >
      <div class="ck-body">
        <div class="ck-row"><span>商品金额</span><b>¥{{ totalAmount.toFixed(2) }}</b></div>
        <div class="ck-row"><span>优惠抵扣</span><b class="price-red">-¥{{ couponDiscount.toFixed(2) }}</b></div>
        <div class="ck-row ck-total"><span>应付</span><b>¥{{ payable.toFixed(2) }}</b></div>
        <div class="ck-coupon-title">优惠券</div>
        <van-loading v-if="couponLoading" size="16" class="ck-loading" />
        <template v-else>
          <div v-if="!coupons.length" class="ck-none">暂无可用优惠券</div>
          <van-radio-group v-else v-model="pickedCouponId">
            <div v-for="c in coupons" :key="c.memberCouponId" class="ck-coupon" :class="{ 'coupon-disabled': !c.trialDiscount }">
              <van-radio :name="c.memberCouponId" :disabled="!c.trialDiscount" checked-color="#1677ff">
                <span class="lc-title">{{ c.name }}</span>
                <span class="ck-coupon-amt">{{ c.trialDiscount ? `-¥${c.trialDiscount}` : '不满足门槛' }}</span>
              </van-radio>
            </div>
          </van-radio-group>
        </template>
        <van-field v-model="remark" label="备注" placeholder="选填" class="ck-remark" />
      </div>
    </van-dialog>

    <AppTabBar />
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { showConfirmDialog, showToast } from 'vant'
import type { ShopCartItem, ShopCheckoutCoupon } from '@matecloud/core'

definePageMeta({ middleware: ['member-auth'] })
useSeoMeta({ title: '购物车 | 公文库', robots: 'noindex' })

const router = useRouter()
const api = useApi()

const loading = ref(true)
const rows = ref<ShopCartItem[]>([])

async function load() {
  loading.value = true
  try { rows.value = await api.cartList() }
  catch (e: any) { showToast(e?.message || '购物车加载失败') }
  finally { loading.value = false }
}
onMounted(load)

const selectedRows = computed(() => rows.value.filter(r => r.selected === 1 && r.valid))
const allSelected = computed(() => rows.value.length > 0 && rows.value.every(r => r.selected === 1 || !r.valid))
const totalAmount = computed(() => selectedRows.value.reduce((s, r) => s + r.subtotal, 0))

async function toggleSelect(row: ShopCartItem) {
  if (!row.valid) return
  const next = row.selected === 1 ? 0 : 1
  row.selected = next as 0 | 1
  try { await api.cartUpdate(row.cartId, { selected: next as 0 | 1 }) }
  catch (e: any) { row.selected = next ? 0 : 1; showToast(e?.message || '操作失败') }
}
async function toggleAll() {
  const target = allSelected.value ? 0 : 1
  const changed = rows.value.filter(r => r.valid && r.selected !== target)
  changed.forEach(r => { r.selected = target as 0 | 1 })
  for (const r of changed) { try { await api.cartUpdate(r.cartId, { selected: target as 0 | 1 }) } catch { /* 单个失败不阻塞 */ } }
}
async function setQuantity(row: ShopCartItem, q: number) {
  const prev = row.quantity
  row.quantity = q
  try {
    await api.cartUpdate(row.cartId, { quantity: q })
    row.subtotal = +(row.price * q).toFixed(2)
  } catch (e: any) { row.quantity = prev; showToast(e?.message || '修改失败') }
}
async function removeRow(row: ShopCartItem) {
  try {
    await api.cartRemove(row.cartId)
    rows.value = rows.value.filter(r => r.cartId !== row.cartId)
    showToast('已删除')
  } catch (e: any) { showToast(e?.message || '删除失败') }
}

// ---- 结算 ----
const showCheckout = ref(false)
const submitting = ref(false)
const coupons = ref<ShopCheckoutCoupon[]>([])
const couponLoading = ref(false)
const pickedCouponId = ref('')
const remark = ref('')

const pickedCoupon = computed(() => coupons.value.find(c => c.memberCouponId === pickedCouponId.value))
const couponDiscount = computed(() => pickedCoupon.value?.trialDiscount ?? 0)
const payable = computed(() => Math.max(totalAmount.value - couponDiscount.value, 0.01))

async function openCheckout() {
  if (!selectedRows.value.length) return
  pickedCouponId.value = ''
  remark.value = ''
  showCheckout.value = true
  couponLoading.value = true
  try {
    const productIds = [...new Set(selectedRows.value.map(r => r.productId))]
    coupons.value = await api.orderCheckoutCoupons(totalAmount.value, productIds)
  } catch { coupons.value = [] }
  finally { couponLoading.value = false }
}

async function submitOrder() {
  submitting.value = true
  try {
    // items 传空 → 后端取购物车勾选行
    const order = await api.orderCreate({ memberCouponId: pickedCouponId.value || undefined, remark: remark.value || undefined })
    showCheckout.value = false
    await showConfirmDialog({
      title: '确认支付',
      message: `订单号 ${order.orderNo}\n应付 ¥${order.payAmount}（模拟支付）`,
      confirmButtonText: '立即支付',
    })
    const paid = await api.orderPay(order.orderId)
    showToast(paid.status === 2 ? '支付成功, 会员已开通' : '支付成功, 等待发货')
    router.replace('/orders')
  } catch (e: any) {
    if (e !== 'cancel') showToast(e?.message || '下单失败')
    else {
      // 只取消支付、订单已生成 → 去订单列表继续支付
      showToast('订单已创建, 可在订单中心支付')
      router.replace('/orders')
    }
  } finally { submitting.value = false }
}
</script>

<style scoped>
.load-center { display: flex; justify-content: center; padding: 40px 0; }
.cart-row { display: flex; align-items: center; gap: 10px; }
.cart-img { width: 56px; height: 56px; border-radius: 8px; object-fit: cover; flex: none; }
.cart-img--ph { display: flex; align-items: center; justify-content: center; background: rgba(22,119,255,0.12); color: #1677ff; font-size: 20px; font-weight: 700; }
.cart-mid { flex: 1; min-width: 0; }
.cart-invalid { font-size: 11px; color: #ee0a24; }
.cart-right { flex: none; }
.swipe-del { height: 100%; width: 62px; border: none; }
.ck-body { padding: 14px 16px 6px; }
.ck-row { display: flex; justify-content: space-between; font-size: 13px; color: #646566; margin-bottom: 8px; }
.ck-total { font-size: 15px; color: #333; border-top: 1px dashed var(--app-border); padding-top: 8px; }
.ck-total b { color: #d9363e; }
.ck-coupon-title { font-size: 13px; font-weight: 700; color: var(--app-gold-deep); margin: 10px 0 6px; }
.ck-loading { justify-content: center; }
.ck-none { font-size: 12px; color: var(--app-muted); padding: 6px 0; }
.ck-coupon { padding: 8px 0; border-bottom: 1px solid #f5f5f5; }
.ck-coupon :deep(.van-radio__label) { display: flex; justify-content: space-between; width: 100%; }
.ck-coupon-amt { color: #d9363e; font-size: 13px; }
.ck-remark { margin-top: 10px; padding: 0; }
</style>
