<template>
  <van-tabbar route safe-area-inset-bottom active-color="#1677ff">
    <van-tabbar-item replace to="/" name="home" icon="shop-o">会员商城</van-tabbar-item>
    <van-tabbar-item replace to="/coupons" name="coupons" icon="coupon-o">优惠券</van-tabbar-item>
    <van-tabbar-item replace to="/cart" name="cart" icon="shopping-cart-o" :badge="cartBadge">购物车</van-tabbar-item>
    <van-tabbar-item replace to="/orders" name="orders" icon="orders-o">订单</van-tabbar-item>
    <van-tabbar-item replace to="/user" name="user" icon="user-o">我的</van-tabbar-item>
  </van-tabbar>
</template>

<script setup lang="ts">
// 底部导航: 购物车角标仅客户端拉取(公开页无侧效应)。
import { onMounted, ref, watch } from 'vue'

const cartBadge = ref('')
const route = useRoute()
const { isLoggedIn } = useMemberSession()
const api = useApi()

async function refreshBadge() {
  if (!isLoggedIn.value) { cartBadge.value = ''; return }
  try {
    const list = await api.cartList()
    const n = list.filter((i) => i.valid).length
    cartBadge.value = n > 0 ? String(n) : ''
  } catch { /* 角标失败不影响浏览 */ }
}

onMounted(refreshBadge)
watch(() => route.fullPath, refreshBadge)
</script>
