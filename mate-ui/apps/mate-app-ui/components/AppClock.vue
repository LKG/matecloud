<template>
  <div class="card clock-card">
    <div class="clock-time">{{ timeText }}</div>
    <div class="clock-date">{{ dateText }}</div>
  </div>
</template>

<script setup lang="ts">
import { onUnmounted, ref } from 'vue'
import solarLunar from 'solarlunar'

// gotab 风大时钟: 仅客户端渲染(SSR 输出占位, 避免 hydration 时间偏差)。
// solarlunar@2 真实 API 为 solar2lunar(), 返回 monthCn/dayCn; 星座按公历日期本地计算。
const WEEK = ['星期日', '星期一', '星期二', '星期三', '星期四', '星期五', '星期六']
const SIGNS = ['摩羯座', '水瓶座', '双鱼座', '白羊座', '金牛座', '双子座', '巨蟹座', '狮子座', '处女座', '天秤座', '天蝎座', '射手座']
// SIGNS 以摩羯座为 0 起始; 每月 day < 切换日属上一个星座(=m-1), 否则属当月星座(m%12)
const SIGN_CUT = [20, 19, 21, 20, 21, 22, 23, 23, 23, 24, 23, 22]

function zodiac(m: number, d: number): string {
  return SIGNS[d < SIGN_CUT[m - 1] ? m - 1 : m % 12]
}

const timeText = ref('--:--')
const dateText = ref('')
let timer: ReturnType<typeof setInterval> | undefined

function tick() {
  const d = new Date()
  timeText.value = `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`
  const l = solarLunar.solar2lunar(d.getFullYear(), d.getMonth() + 1, d.getDate())
  dateText.value = `${d.getFullYear()}年${d.getMonth() + 1}月${d.getDate()}日 ${WEEK[d.getDay()]} · 农历${l.monthCn}${l.dayCn} · ${zodiac(d.getMonth() + 1, d.getDate())}`
}

onMounted(() => {
  tick()
  timer = setInterval(tick, 10_000)
})
onUnmounted(() => clearInterval(timer))
</script>

<style scoped>
.clock-card { text-align: center; padding: 22px 14px 18px; }
</style>
