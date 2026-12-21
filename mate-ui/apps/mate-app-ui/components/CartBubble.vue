<template>
  <div
    v-show="visible"
    class="cart-bubble"
    :class="{ 'cart-bubble--drag': dragging }"
    :style="bubbleStyle"
    @pointerdown="onDown"
    @pointermove="onMove"
    @pointerup="onUp"
    @pointercancel="onUp"
  >
    <van-icon name="shopping-cart-o" size="22" />
    <span v-if="badge" class="bubble-badge">{{ badge }}</span>
  </div>
</template>

<script setup lang="ts">
// 购物车浮动气泡: 从 tabbar 收敛而来。支持触摸/鼠标拖拽,
// 松手后自动贴边(默认吸右侧), 轻点(位移<6px)进入购物车页; /cart 页隐藏。
import { computed, onMounted, ref, watch } from 'vue'
import { navigateTo } from '#app'

const SIZE = 52
const GAP = 12

const route = useRoute()
const api = useApi()
const { isLoggedIn } = useMemberSession()

const dragging = ref(false)
const x = ref(0)
const y = ref(0)
const badge = ref('')

const visible = computed(() => route.path !== '/cart')
const bubbleStyle = computed(() => ({ transform: `translate(${x.value}px, ${y.value}px)` }))

let pid = -1
let sx = 0
let sy = 0
let ox = 0
let oy = 0
let moved = false

function clampY(v: number) {
  return Math.min(Math.max(v, 72), window.innerHeight - SIZE - 96)
}
function snapX(cx: number) {
  // 按气泡中心离哪侧近贴哪边; 初始与默认均在右侧
  return cx + SIZE / 2 < window.innerWidth / 2 ? GAP : window.innerWidth - SIZE - GAP
}
function initPos() {
  x.value = window.innerWidth - SIZE - GAP
  y.value = clampY(Math.round(window.innerHeight * 0.52))
}

function onDown(e: PointerEvent) {
  dragging.value = true
  moved = false
  pid = e.pointerId
  sx = e.clientX
  sy = e.clientY
  ox = x.value
  oy = y.value
  ;(e.currentTarget as HTMLElement).setPointerCapture(pid)
}
function onMove(e: PointerEvent) {
  if (!dragging.value || e.pointerId !== pid) return
  const dx = e.clientX - sx
  const dy = e.clientY - sy
  if (Math.abs(dx) > 6 || Math.abs(dy) > 6) moved = true
  x.value = Math.min(Math.max(ox + dx, GAP), window.innerWidth - SIZE - GAP)
  y.value = clampY(oy + dy)
}
function onUp(e: PointerEvent) {
  if (!dragging.value || e.pointerId !== pid) return
  dragging.value = false
  if (!moved) {
    navigateTo('/cart')
    return
  }
  // 松手自动贴边 + 过渡动画(--drag 关闭 transition)
  x.value = snapX(x.value)
  y.value = clampY(y.value)
}

function onResize() {
  x.value = snapX(x.value)
  y.value = clampY(y.value)
}

async function refreshBadge() {
  if (!isLoggedIn.value) { badge.value = ''; return }
  try {
    const list = await api.cartList()
    const n = list.filter((i) => i.valid).length
    badge.value = n > 0 ? (n > 99 ? '99+' : String(n)) : ''
  } catch { /* 角标失败不影响浏览 */ }
}

onMounted(() => {
  initPos()
  window.addEventListener('resize', onResize)
  refreshBadge()
})
watch(() => route.fullPath, refreshBadge)
</script>

<style scoped>
.cart-bubble {
  position: fixed;
  top: 0;
  left: 0;
  z-index: 200;
  width: 52px;
  height: 52px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #1677ff;
  background: rgba(255, 255, 255, 0.82);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border: 1px solid rgba(22, 119, 255, 0.18);
  box-shadow: 0 6px 20px rgba(22, 119, 255, 0.22);
  cursor: grab;
  user-select: none;
  touch-action: none;
  transition: transform 0.25s ease-out;
}
.cart-bubble--drag { transition: none; cursor: grabbing; }
.bubble-badge {
  position: absolute;
  top: -2px;
  right: -4px;
  min-width: 17px;
  height: 17px;
  padding: 0 4px;
  border-radius: 9px;
  background: #ee0a24;
  color: #fff;
  font-size: 11px;
  line-height: 17px;
  text-align: center;
}
</style>
