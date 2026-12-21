<template>
  <!-- AI 聊天会话入口(参考京东"东东"): 悬浮于底部导航卡最左端, 与导航项区隔; 功能开发中暂不跳转 -->
  <div class="ai-float" @click="aiComingSoon">
    <div class="ai-avatar">
      <van-icon name="chat-o" />
      <span class="ai-badge">AI</span>
    </div>
    <span class="ai-label">AI助手</span>
  </div>

  <van-tabbar route safe-area-inset-bottom active-color="#1677ff" class="nav-shell">
    <van-tabbar-item replace to="/calendar" name="nav-home" icon="calendar-o">首页</van-tabbar-item>
    <van-tabbar-item replace to="/user" name="user" icon="user-o">我的</van-tabbar-item>
  </van-tabbar>
</template>

<script setup lang="ts">
import { showToast } from 'vant'
// 底部导航(2 项, 京东风悬浮圆角卡): 首页=公共挂历; 会员商城入口已下架(页面保留,
// 经个人中心/套餐页进入); 订单/优惠券入口收进个人中心,
// 购物车改为全局浮动气泡 CartBubble(见 app.vue)。
function aiComingSoon() {
  showToast({ message: 'AI 聊天会话正在紧张开发中, 敬请期待', icon: 'warning-o' })
}
</script>

<style scoped>
/* 注意: van-tabbar 根元素会继承本组件 data-v 属性, 直接写类选择器即可;
   若用 :deep(.van-tabbar) 会编译成后代选择器反而匹配不到自身。 */
.van-tabbar.nav-shell {
  left: 12px;
  right: 12px; /* 左右留白对称, 圆角一致 */
  width: auto; /* 覆盖 Vant 默认 width:100%, 否则 right 被忽略导致右侧溢出 */
  bottom: calc(env(safe-area-inset-bottom, 0px) + 10px);
  height: 58px;
  border-top: none;
  border-radius: 29px;
  box-shadow: 0 4px 18px rgba(0, 0, 0, 0.10);
  padding-left: 40px; /* 导航项避开左侧探入的 AI 球 */
}
/* Vant hairline 伪元素是直角 1px 白线, 不跟随圆角——深色页面下会在弧角外漏白线 */
.van-tabbar.nav-shell::after {
  display: none;
}
:deep(.van-tabbar-item__icon) { font-size: 20px; }

/* AI 球: 统一贴屏幕最左, 宽度的 1/5 被屏幕隐藏, 右侧探入导航卡左缘 */
.ai-float {
  position: fixed;
  left: 0;
  bottom: calc(env(safe-area-inset-bottom, 0px) + 9px);
  z-index: 2002; /* 压在导航卡之上 */
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 1px;
  cursor: pointer;
  -webkit-tap-highlight-color: transparent;
}
.ai-avatar {
  position: relative;
  margin-left: -10px; /* 球宽 50(含描边), 左 1/5 藏进屏幕边缘外 */
  width: 46px;
  height: 46px;
  border-radius: 50%;
  background: linear-gradient(135deg, #4f9dff, #7a5cff);
  border: 2px solid #fff;
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 24px;
  box-shadow: 0 3px 12px rgba(79, 157, 255, 0.5);
}
.ai-badge {
  position: absolute;
  top: -4px;
  right: -8px;
  font-size: 8px;
  font-weight: 700;
  line-height: 1;
  padding: 2px 4px;
  border-radius: 7px;
  background: #ff5a5f;
  color: #fff;
  border: 1px solid #fff;
}
.ai-label { font-size: 9px; color: rgba(0, 0, 0, 0.55); line-height: 1.2; margin-left: 2px; }
</style>
