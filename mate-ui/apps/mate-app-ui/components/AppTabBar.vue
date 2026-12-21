<template>
  <van-tabbar route safe-area-inset-bottom active-color="#1677ff">
    <van-tabbar-item replace to="/" name="home" icon="shop-o">会员商城</van-tabbar-item>
    <van-tabbar-item replace to="/user" name="user" icon="user-o">我的</van-tabbar-item>
  </van-tabbar>
</template>

<script setup lang="ts">
// 底部导航(收敛后仅 2 项): 订单/优惠券入口收进个人中心,
// 购物车改为全局浮动气泡 CartBubble(见 app.vue)。
</script>
