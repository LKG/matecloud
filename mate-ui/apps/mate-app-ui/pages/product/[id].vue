<template>
  <div class="page">
    <van-nav-bar title="商品详情" left-arrow @click-left="router.back()" />

    <van-loading v-if="pending" class="load-center" />
    <template v-else-if="product">
      <div class="card pd-card">
        <!-- 多图轮播(后端 images, 兼容旧单封面) -->
        <van-swipe v-if="gallery.length" :loop="gallery.length > 1" :indicator="gallery.length > 1 ? 'dots' : false" class="pd-swipe" lazy-render>
          <van-swipe-item v-for="src in gallery" :key="src">
            <img :src="src" class="pd-cover" alt="" />
          </van-swipe-item>
        </van-swipe>
        <!-- 主视频 -->
        <video v-if="product.videoUrl" :src="product.videoUrl" controls preload="none" class="pd-video" />
        <span v-if="product.tag" class="pkg-tag">{{ product.tag }}</span>
        <h1 class="pd-name">{{ product.name }}</h1>
        <div class="pd-sub-row">
          <div class="pd-sub">{{ product.subtitle }}</div>
          <van-tag v-if="product.category" round color="#eef4ff" style="color:#1677ff; padding:2px 8px; flex-shrink:0">{{ product.category }}</van-tag>
        </div>
        <div class="pkg-price-row">
          <span class="pkg-price"><small>¥</small>{{ product.price }}</span>
          <s v-if="product.originalPrice" class="pkg-origin">¥{{ product.originalPrice }}</s>
          <span v-if="product.durationDays" class="pkg-days">{{ product.durationDays }} 天</span>
          <span v-if="product.pointsGift" class="pkg-days">赠 {{ product.pointsGift }} 积分</span>
          <span class="pd-sales">已售 {{ product.sales ?? 0 }}</span>
        </div>
        <div class="benefit-row">
          <span v-for="b in parseBenefits(product.benefits)" :key="b" class="benefit-chip">{{ b }}</span>
        </div>
      </div>

      <div v-if="product.detail" class="card">
        <div class="blk-title">图文详情</div>
        <p class="pd-detail">{{ product.detail }}</p>
      </div>

      <div class="pd-actions">
        <van-button block round plain color="#1677ff" icon="add-o" :loading="adding" @click="addToCart">加入购物车</van-button>
        <van-button block round color="#1677ff" :loading="buying" @click="buyNow">
          {{ product.type === 1 ? '立即开通' : '立即购买' }}
        </van-button>
      </div>
    </template>
    <div v-else class="empty-tip">商品不存在或已下架</div>

    <AppTabBar />
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { showConfirmDialog, showToast } from 'vant'
import { parseBenefits, parseImages } from '~/utils/fmt'

// SEO: SSR 渲染商品名/描述/结构化标题
const route = useRoute()
const router = useRouter()
const api = useApi()
const id = String(route.params.id)

const { data: product, pending } = await useAsyncData(`shop-product-${id}`, () => api.product(id).catch(() => null))

const gallery = computed(() => parseImages(product.value?.images, product.value?.coverUrl))

useSeoMeta({
  title: () => product.value ? `${product.value.name} - 公文库会员商城` : '商品详情 | 公文库',
  description: () => product.value ? (product.value.subtitle || product.value.name) : '公文库会员商城商品',
  ogTitle: () => product.value?.name || '商品详情',
  ogDescription: () => product.value?.subtitle || '',
  ogImage: () => gallery.value[0] || undefined,
})

const adding = ref(false)
const buying = ref(false)

async function addToCart() {
  if (!requireLogin(route.fullPath)) return
  adding.value = true
  try {
    await api.cartAdd(id, 1)
    showToast('已加入购物车')
  } catch (e: any) { showToast(e?.message || '加购失败') }
  finally { adding.value = false }
}

async function buyNow() {
  if (!requireLogin(route.fullPath)) return
  buying.value = true
  try {
    const order = await api.orderCreate({ items: [{ productId: id, quantity: 1 }] })
    await showConfirmDialog({
      title: '确认支付',
      message: `订单号 ${order.orderNo}\n应付 ¥${order.payAmount}（模拟支付）`,
      confirmButtonText: '立即支付',
    })
    const paid = await api.orderPay(order.orderId)
    showToast(paid.status === 2 ? '支付成功' : '支付成功, 等待发货')
    router.push('/orders')
  } catch (e: any) {
    if (e !== 'cancel' && e?.message) showToast(e.message)
  } finally { buying.value = false }
}
</script>

<style scoped>
.load-center { display: flex; justify-content: center; padding: 40px 0; }
.pd-card { position: relative; overflow: hidden; }
.pd-swipe { border-radius: 8px; overflow: hidden; margin-bottom: 10px; }
.pd-cover { width: 100%; aspect-ratio: 1; object-fit: cover; display: block; }
.pd-video { width: 100%; border-radius: 8px; margin-bottom: 10px; background: #000; display: block; }
.pd-sub-row { display: flex; align-items: center; gap: 8px; }
.pd-name { font-size: 19px; color: rgba(0,0,0,0.88); margin: 0 0 4px; }
.pd-sub { font-size: 13px; color: rgba(0,0,0,0.6); }
.pd-sales { margin-left: auto; font-size: 12px; color: rgba(0,0,0,0.4); }
.blk-title { font-size: 14px; font-weight: 700; color: rgba(0,0,0,0.88); margin-bottom: 8px; }
.pd-detail { font-size: 13px; color: #6b5f45; line-height: 1.8; margin: 0; white-space: pre-wrap; }
.pd-actions { display: flex; gap: 12px; margin-top: 18px; }
</style>
