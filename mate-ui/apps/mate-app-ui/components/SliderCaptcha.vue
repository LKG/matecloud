<template>
  <van-popup v-model:show="visible" round :close-on-click-overlay="true" @after-leave="onClosed">
    <div class="cap-pop">
      <div class="cap-title">{{ title }}</div>
      <div class="slider-captcha" :class="{ success: state === 'success', fail: state === 'fail' }">
        <div class="captcha-image-wrap" ref="imageWrapRef">
          <img v-if="challenge" :src="'data:image/png;base64,' + challenge.originalImageBase64" class="captcha-bg" draggable="false" alt="" />
          <div v-else class="captcha-placeholder"><span>加载中...</span></div>
          <img v-if="challenge" :src="'data:image/png;base64,' + challenge.jigsawImageBase64" class="captcha-piece" :style="{ left: moveBlockLeft + 'px' }" draggable="false" alt="" />
          <div v-if="state === 'success'" class="captcha-overlay success-overlay"><span class="overlay-icon">&#10003;</span><span>验证成功</span></div>
          <div v-else-if="state === 'fail'" class="captcha-overlay fail-overlay"><span class="overlay-icon">&#10007;</span><span>验证失败，请重试</span></div>
          <button class="refresh-btn" @click.stop="loadChallenge">↻</button>
        </div>
        <div class="slider-track">
          <div class="slider-bar" :style="{ width: moveBlockLeft + 'px' }" />
          <div class="slider-thumb" :style="{ left: moveBlockLeft + 'px' }" @mousedown.prevent="startDrag" @touchstart.prevent="startDrag">›</div>
          <span v-if="state !== 'success'" class="slider-hint">拖动滑块完成拼图</span>
        </div>
      </div>
    </div>
  </van-popup>
</template>

<script setup lang="ts">
// 行为滑块验证码(captcha-plus blockPuzzle): 移植自 @matecloud/core SliderCaptcha,
// 去 Element 依赖改 Vant popup; 通过后 emit('verified', captchaVerification)。
import { ref } from 'vue'
import CryptoJS from 'crypto-js'

withDefaults(defineProps<{ title?: string }>(), { title: '请完成安全验证' })
const emit = defineEmits<{ (e: 'verified', token: string): void; (e: 'cancel'): void }>()

const IMG_W = 310
const CAPTCHA_TYPE = 'blockPuzzle'

const visible = ref(false)
type St = 'loading' | 'idle' | 'dragging' | 'verifying' | 'success' | 'fail'
const state = ref<St>('loading')
const challenge = ref<{ originalImageBase64: string; jigsawImageBase64: string; token: string; secretKey: string } | null>(null)
const moveBlockLeft = ref(0)
const imageWrapRef = ref<HTMLElement | null>(null)
const api = useApi()

let startX = 0
let startLeft = 0
let verified = false

function open() {
  verified = false
  visible.value = true
  resetState()
  setTimeout(() => loadChallenge(), 50)
}
function onClosed() {
  removeDragListeners()
  if (!verified) emit('cancel')
}
function resetState() {
  state.value = 'loading'
  challenge.value = null
  moveBlockLeft.value = 0
}

async function loadChallenge() {
  resetState()
  try {
    challenge.value = await api.captchaGet()
    state.value = 'idle'
  } catch { state.value = 'fail' }
}

function aesEncrypt(word: string, keyWord: string): string {
  const key = CryptoJS.enc.Utf8.parse(keyWord)
  const srcs = CryptoJS.enc.Utf8.parse(word)
  return CryptoJS.AES.encrypt(srcs, key, { mode: CryptoJS.mode.ECB, padding: CryptoJS.pad.Pkcs7 }).toString()
}

function startDrag(e: MouseEvent | TouchEvent) {
  if (state.value !== 'idle') return
  state.value = 'dragging'
  startX = 'touches' in e ? e.touches[0].clientX : e.clientX
  startLeft = moveBlockLeft.value
  document.addEventListener('mousemove', onDrag)
  document.addEventListener('mouseup', endDrag)
  document.addEventListener('touchmove', onDrag, { passive: false })
  document.addEventListener('touchend', endDrag)
}

function onDrag(e: MouseEvent | TouchEvent) {
  if (state.value !== 'dragging') return
  if ('cancelable' in e && e.cancelable) e.preventDefault()
  const clientX = 'touches' in e ? e.touches[0].clientX : e.clientX
  const barW = imageWrapRef.value?.clientWidth ?? IMG_W
  let newLeft = startLeft + (clientX - startX)
  if (newLeft < 0) newLeft = 0
  if (newLeft > barW - 47) newLeft = barW - 47
  moveBlockLeft.value = newLeft
}

async function endDrag() {
  removeDragListeners()
  if (state.value !== 'dragging') return
  state.value = 'verifying'
  const ch = challenge.value
  if (!ch) { state.value = 'fail'; return }

  const barW = imageWrapRef.value?.clientWidth ?? IMG_W
  const moveLeftDistance = (moveBlockLeft.value * 310) / barW
  const pointPlain = JSON.stringify({ x: moveLeftDistance, y: 5.0 })
  const pointJson = ch.secretKey ? aesEncrypt(pointPlain, ch.secretKey) : pointPlain

  try {
    await api.captchaCheck({ captchaType: CAPTCHA_TYPE, token: ch.token, pointJson })
    const captchaVerification = aesEncrypt(ch.token + '---' + pointPlain, ch.secretKey)
    state.value = 'success'
    verified = true
    setTimeout(() => {
      visible.value = false
      emit('verified', captchaVerification)
    }, 500)
  } catch {
    state.value = 'fail'
    setTimeout(() => loadChallenge(), 1000)
  }
}

function removeDragListeners() {
  document.removeEventListener('mousemove', onDrag)
  document.removeEventListener('mouseup', endDrag)
  document.removeEventListener('touchmove', onDrag)
  document.removeEventListener('touchend', endDrag)
}

defineExpose({ open })
</script>

<style scoped>
.cap-pop { width: 350px; padding: 18px 20px 20px; }
.cap-title { font-size: 15px; font-weight: 600; color: rgba(0,0,0,0.88); text-align: center; margin-bottom: 14px; }
.slider-captcha { display: flex; flex-direction: column; align-items: center; user-select: none; }
.captcha-image-wrap { position: relative; width: 310px; height: 155px; border-radius: 8px; overflow: hidden; background: #f0f2f5; border: 1px solid #e4e7ed; }
.captcha-bg { width: 310px; height: 155px; display: block; pointer-events: none; }
.captcha-placeholder { width: 100%; height: 100%; display: flex; align-items: center; justify-content: center; font-size: 13px; color: #909399; }
.captcha-piece { position: absolute; top: 0; left: 0; height: 155px; width: auto; pointer-events: none; filter: drop-shadow(0 2px 6px rgba(0,0,0,.35)); }
.captcha-overlay { position: absolute; inset: 0; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 6px; color: #fff; font-size: 14px; font-weight: 600; }
.success-overlay { background: rgba(103,194,58,.82); }
.fail-overlay { background: rgba(245,108,108,.82); }
.overlay-icon { font-size: 30px; line-height: 1; }
.refresh-btn { position: absolute; top: 6px; right: 6px; width: 28px; height: 28px; border: none; border-radius: 50%; background: rgba(0,0,0,.3); color: #fff; font-size: 16px; cursor: pointer; }
.slider-track { position: relative; width: 310px; height: 40px; margin-top: 12px; border-radius: 20px; background: #f0f2f5; border: 1px solid #e4e7ed; overflow: hidden; }
.slider-bar { position: absolute; top: 0; left: 0; bottom: 0; background: rgba(183,155,86,.25); pointer-events: none; }
.slider-hint { position: absolute; inset: 0; display: flex; align-items: center; justify-content: center; font-size: 12px; color: #909399; pointer-events: none; }
.success .slider-hint { display: none; }
.slider-thumb { position: absolute; top: 0; bottom: 0; width: 40px; background: #1677ff; border-radius: 20px; cursor: grab; display: flex; align-items: center; justify-content: center; color: #fff; font-size: 20px; z-index: 2; }
.success .slider-thumb { background: #67c23a; }
.fail .slider-thumb { background: #f56c6c; }
</style>
