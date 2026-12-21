<template>
  <div class="app-shell">
    <NuxtPage />
    <!-- 全局浮动购物车气泡(仅客户端渲染, 依赖 window 定位) -->
    <ClientOnly>
      <CartBubble />
    </ClientOnly>
  </div>
</template>
