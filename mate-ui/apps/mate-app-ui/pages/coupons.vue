<template>
  <div class="page">
    <van-nav-bar title="优惠券" left-arrow @click-left="router.back()" />

    <van-tabs v-model:active="tab" color="#1677ff" title-active-color="rgba(0,0,0,0.88)" sticky offset-top="46" @change="onTabChange">
      <!-- 领券中心 -->
      <van-tab title="领券中心">
        <van-loading v-if="centerLoading" class="load-center" />
        <template v-else>
          <div v-if="!centerList.length" class="empty-tip">暂无可领取的优惠券</div>
          <div v-for="c in centerList" :key="c.id" class="card coupon-card">
            <div class="coupon-left">
              <span class="coupon-amount">{{ couponAmountText(c.couponType, c.discount) }}</span>
              <span class="coupon-cond">{{ c.minAmount ? `满${c.minAmount}可用` : '无门槛' }}</span>
            </div>
            <div class="coupon-mid">
              <div class="coupon-name">
                {{ c.name }}
                <span v-if="c.tag" class="pkg-days" style="margin-left:6px">{{ c.tag }}</span>
                <van-tag v-if="userScopeText(c.userScope)" round color="#fff7e6" style="color:#fa8c16; margin-left:6px; padding:1px 7px">{{ userScopeText(c.userScope) }}</van-tag>
              </div>
              <div class="coupon-desc">{{ c.descText || timeText(c) }}</div>
              <div class="coupon-expire">{{ timeText(c) }}</div>
            </div>
            <div class="coupon-right">
              <van-button
                round size="small" color="#1677ff"
                :disabled="!c.canReceive"
                :loading="receiving === c.id"
                @click="receive(c)"
              >{{ c.canReceive ? '领取' : (c.receivedByMe ? `已领 ${c.receivedByMe}` : '暂不可领') }}</van-button>
            </div>
          </div>
        </template>
      </van-tab>

      <!-- 我的券包 -->
      <van-tab title="我的券包">
        <van-tabs v-model:active="mineStatus" type="card" class="mine-sub" @change="loadMine">
          <van-tab title="未使用" :name="1" />
          <van-tab title="已使用" :name="2" />
          <van-tab title="已过期" :name="3" />
        </van-tabs>
        <van-loading v-if="mineLoading" class="load-center" />
        <template v-else>
          <div v-if="!mineList.length" class="empty-tip">
            暂无{{ mineStatus === 1 ? '可用' : mineStatus === 2 ? '已使用' : '过期' }}优惠券
          </div>
          <div
            v-for="c in mineList" :key="c.id"
            class="card coupon-card" :class="{ 'coupon-disabled': c.status !== 1 }"
          >
            <div class="coupon-left" :class="{ 'coupon-left--used': c.status === 2, 'coupon-left--exp': c.status === 3 }">
              <span class="coupon-amount">{{ couponAmountText(c.couponType, c.discount) }}</span>
              <span class="coupon-cond">{{ c.minAmount ? `满${c.minAmount}可用` : '无门槛' }}</span>
            </div>
            <div class="coupon-mid">
              <div class="coupon-name">{{ c.name }}</div>
              <div class="coupon-desc">券码 {{ c.code }} · {{ c.source === 2 ? '官方发放' : '主动领取' }}</div>
              <div class="coupon-expire">
                {{ c.status === 2 ? `已于 ${fmtDate(c.usedAt)} 使用` : `有效期至 ${fmtDate(c.expireAt)}` }}
              </div>
            </div>
            <div class="coupon-right">
              <van-tag v-if="c.status !== 1" plain :type="c.status === 2 ? 'default' : 'danger'">{{ c.status === 2 ? '已使用' : '已过期' }}</van-tag>
              <van-button v-else round plain size="small" color="#1677ff" @click="router.replace('/')">去使用</van-button>
            </div>
          </div>
        </template>
      </van-tab>
    </van-tabs>

    <AppTabBar />
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import { showToast } from 'vant'
import type { ShopCouponCenterItem, ShopMemberCoupon } from '@matecloud/core'
import { couponAmountText, fmtDate, userScopeText } from '~/utils/fmt'

definePageMeta({ middleware: ['member-auth'] })
useSeoMeta({ title: '优惠券 | 公文库', robots: 'noindex' })

const router = useRouter()
const api = useApi()

const tab = ref(0)
const receiving = ref('')

// ---- 领券中心 ----
const centerLoading = ref(true)
const centerList = ref<ShopCouponCenterItem[]>([])

function timeText(c: ShopCouponCenterItem): string {
  if (c.timeType === 2 && c.startAt && c.endAt) return `${fmtDate(c.startAt, false)} 至 ${fmtDate(c.endAt, false)}`
  return c.days ? `领取后 ${c.days} 天内有效` : '长期有效'
}

async function loadCenter() {
  centerLoading.value = true
  try { centerList.value = await api.couponCenter() }
  catch (e: any) { showToast(e?.message || '加载失败') }
  finally { centerLoading.value = false }
}

async function receive(c: ShopCouponCenterItem) {
  receiving.value = c.id
  try {
    await api.couponReceive(c.id)
    showToast('领取成功, 快去看看券包吧')
    await loadCenter()
  } catch (e: any) { showToast(e?.message || '领取失败') }
  finally { receiving.value = '' }
}

// ---- 我的券包 ----
const mineStatus = ref<1 | 2 | 3>(1)
const mineLoading = ref(true)
const mineList = ref<ShopMemberCoupon[]>([])
const mineLoaded = ref(false)

async function loadMine() {
  mineLoading.value = true
  try {
    mineList.value = await api.couponMine(mineStatus.value)
    mineLoaded.value = true
  } catch (e: any) { showToast(e?.message || '加载失败') }
  finally { mineLoading.value = false }
}

function onTabChange(i: number) {
  if (i === 1 && !mineLoaded.value) loadMine()
}

onMounted(() => { loadCenter(); loadMine() })
</script>

<style scoped>
.load-center { display: flex; justify-content: center; padding: 40px 0; }
.mine-sub { margin: 10px 2px 12px; }
.coupon-card :deep(.van-button--plain) { background: transparent; }
</style>
