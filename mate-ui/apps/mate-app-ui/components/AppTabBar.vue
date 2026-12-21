<template>
  <van-tabbar route safe-area-inset-bottom active-color="#1677ff">
    <van-tabbar-item replace to="/" name="home" icon="shop-o">会员商城</van-tabbar-item>

    <!-- AI 聊天会话入口(参考京东"东东"样式): 功能开发中, 暂不跳转 -->
    <div class="ai-entry" @click="aiComingSoon">
      <div class="ai-avatar">
        <van-icon name="chat-o" />
        <span class="ai-badge">AI</span>
      </div>
      <span class="ai-label">AI助手</span>
    </div>

    <van-tabbar-item replace to="/user" name="user" icon="user-o">我的</van-tabbar-item>
  </van-tabbar>
</template>

<script setup lang="ts">
import { showToast } from 'vant'
// 底部导航(收敛后仅 2 项 + 中间 AI 入口): 订单/优惠券入口收进个人中心,
// 购物车改为全局浮动气泡 CartBubble(见 app.vue)。
function aiComingSoon() {
  showToast({ message: 'AI 聊天会话正在紧张开发中, 敬请期待', icon: 'warning-o' })
}
</script>

<style scoped>
.ai-entry {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 2px;
  padding-bottom: 4px;
  cursor: pointer;
  -webkit-tap-highlight-color: transparent;
}
.ai-avatar {
  position: relative;
  width: 30px;
  height: 30px;
  border-radius: 50%;
  background: linear-gradient(135deg, #4f9dff, #7a5cff);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 17px;
  box-shadow: 0 2px 8px rgba(79, 157, 255, 0.35);
}
.ai-badge {
  position: absolute;
  top: -6px;
  right: -10px;
  font-size: 8px;
  font-weight: 700;
  line-height: 1;
  padding: 2px 4px;
  border-radius: 7px;
  background: #ff5a5f;
  color: #fff;
}
.ai-label { font-size: 10px; color: rgba(0, 0, 0, 0.55); }
</style>
