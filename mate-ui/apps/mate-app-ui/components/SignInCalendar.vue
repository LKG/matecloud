<template>
  <div class="card">
    <div class="sc-head">
      <van-icon name="arrow-left" class="sc-moon-btn" @click="shift(-1)" />
      <span class="sc-moon">{{ monthLabel }}</span>
      <van-icon name="arrow" class="sc-moon-btn" @click="shift(1)" />
      <div class="sc-grow"></div>
      <van-button
        v-if="isCurrentMonth" size="small" round
        color="#1677ff" :loading="signing" :disabled="signedToday || !isLoggedIn"
        @click="doSignIn"
      >{{ signedToday ? '已签到' : '签到' }}</van-button>
    </div>

    <div class="cal-grid">
      <span v-for="w in WEEK" :key="w" class="cal-wk">{{ w }}</span>
      <div
        v-for="cell in cells" :key="cell.key"
        class="cal-day"
        :class="{
          'cal-day--out': !cell.inMonth,
          'cal-day--today': cell.isToday,
          'cal-day--done': cell.signed,
          'cal-day--picked': cell.dateStr === picked,
        }"
        :title="cell.signed ? `连签${cell.continuousDays ?? '-'}天 +${cell.points ?? '-'}积分` : undefined"
        @click="cell.inMonth && pick(cell.dateStr)"
      >
        {{ cell.day }}
        <i v-if="cell.signed" class="cal-dot" :class="{ 'cal-dot--makeup': cell.makeup }" />
      </div>
    </div>

    <!-- 选中日: 本月漏签日可补签(消耗补签卡) -->
    <div v-if="canMakeUp" class="mk-entry">
      <span class="mke-txt">{{ picked }} 漏签了</span>
      <van-button size="mini" round color="#ff6a00" @click="openMakeUp">用补签卡补签</van-button>
    </div>

    <!-- 选中日的电影/图书推荐(mate-notice 公共挂历) -->
    <div v-if="picked" class="rec-block">
      <van-loading v-if="recLoading" size="16" class="rec-loading" />
      <template v-else>
        <div v-if="movie" class="rec-row">
          <van-icon name="play-circle-o" class="rec-ico" />
          <div class="rec-mid">
            <div class="rec-title">{{ movie.movies?.[0]?.movieName || '今日无推荐' }}</div>
            <div class="rec-sub">{{ movie.movies?.[0]?.calendarCopy || movie.message }}</div>
          </div>
          <span v-if="movie.movies?.[0]?.doubanScore" class="rec-score">{{ movie.movies[0].doubanScore }}</span>
        </div>
        <div v-if="book" class="rec-row">
          <van-icon name="bookmark-o" class="rec-ico" />
          <div class="rec-mid">
            <div class="rec-title">{{ book.books?.[0]?.bookName || '今日无推荐' }}</div>
            <div class="rec-sub">{{ book.books?.[0]?.calendarCopy || book.message }}</div>
          </div>
          <span v-if="book.books?.[0]?.doubanScore" class="rec-score">{{ book.books[0].doubanScore }}</span>
        </div>
      </template>
    </div>

    <div v-if="isLoggedIn && signedCount" class="sc-tip">
      本月签到 {{ signedCount }} 天{{ streakText ? ` · 当前连签 ${streakText} 天` : '' }}{{ makeupCards ? ` · 补签卡 ${makeupCards} 张` : '' }}
    </div>
    <div v-else-if="!isLoggedIn" class="sc-tip">登录后可用每日签到领积分</div>

    <!-- 补签确认弹窗: 卡余额/补签/积分兑换/购买 -->
    <van-dialog
      v-model:show="mkShow" title="补签确认" show-cancel-button
      confirm-button-text="确认补签" cancel-button-text="先不了"
      :confirm-button-disabled="!makeupCards || mkBusy" :loading="mkBusy"
      @confirm="doMakeUp"
    >
      <div class="mk-body">
        <div class="mk-date">补签日: {{ picked }}</div>
        <div class="mk-line">补签卡余额: <b>{{ makeupCards }}</b> 张 · 积分: <b>{{ points }}</b></div>
        <div class="mk-note">每次补签消耗 1 张, 仅回填记录不产生当日积分/成长值</div>
        <div class="mk-acts">
          <van-button size="small" plain color="#ff6a00" :loading="exChanging" @click.stop="doExchange">200 积分兑换 1 张</van-button>
          <van-button size="small" plain @click.stop="gotoBuyCard">购买补签卡</van-button>
        </div>
      </div>
    </van-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { showToast } from 'vant'
import type { CalendarOfDay, MemberSignInDay } from '~/composables/useApi'

// gotab 首页日历卡: 月历网格 + 签到日高亮(数据来自 /member/sign-ins)。
const WEEK = ['日', '一', '二', '三', '四', '五', '六']

const api = useApi()
const { isLoggedIn } = useMemberSession()
const emit = defineEmits<{ signed: [] }>()

const now = new Date()
const cursor = ref({ y: now.getFullYear(), m: now.getMonth() + 1 })
const days = ref<MemberSignInDay[]>([])
const signing = ref(false)

const isCurrentMonth = computed(
  () => cursor.value.y === now.getFullYear() && cursor.value.m === now.getMonth() + 1,
)
const monthLabel = computed(() => `${cursor.value.y} 年 ${cursor.value.m} 月`)
const monthKey = computed(() => `${cursor.value.y}-${String(cursor.value.m).padStart(2, '0')}`)

interface Cell { key: string; day: number; inMonth: boolean; isToday: boolean; signed: boolean; makeup?: boolean; dateStr: string; points?: number; continuousDays?: number }
const cells = computed<Cell[]>(() => {
  const { y, m } = cursor.value
  const first = new Date(y, m - 1, 1)
  const dim = new Date(y, m, 0).getDate()          // 当月天数
  const lead = first.getDay()                        // 当月 1 号是周几(周日开头)
  const signedMap = new Map(days.value.map(d => [Number(d.date.slice(8, 10)), d]))
  const todayStr = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`
  const out: Cell[] = []
  const prevDim = new Date(y, m - 1, 0).getDate()
  const mk = (yy: number, mm: number, dd: number) => `${yy}-${String(mm).padStart(2, '0')}-${String(dd).padStart(2, '0')}`
  for (let i = lead - 1; i >= 0; i--) {
    out.push({ key: `p${i}`, day: prevDim - i, inMonth: false, isToday: false, signed: false, dateStr: '' })
  }
  for (let d = 1; d <= dim; d++) {
    const s = signedMap.get(d)
    out.push({
      key: `${monthKey.value}-${d}`, day: d, inMonth: true,
      isToday: todayStr === mk(y, m, d),
      signed: !!s, makeup: s?.isMakeup === 1, points: s?.points, continuousDays: s?.continuousDays,
      dateStr: mk(y, m, d),
    })
  }
  while (out.length % 7 !== 0) out.push({ key: `n${out.length}`, day: out.length - dim - lead + 1, inMonth: false, isToday: false, signed: false, dateStr: '' })
  return out
})

const signedCount = computed(() => days.value.length)
const streakText = computed(() => {
  // 今日/昨日签过 → 取最近一条连签数
  const last = days.value[days.value.length - 1]
  if (!last) return ''
  const yd = new Date(now.getTime() - 86400000)
  const ymd = `${yd.getFullYear()}-${String(yd.getMonth() + 1).padStart(2, '0')}-${String(yd.getDate()).padStart(2, '0')}`
  return (last.date === todayStr() || last.date === ymd) ? String(last.continuousDays ?? '') : ''
})
function todayStr() {
  return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`
}
const signedToday = computed(() => days.value.some(d => d.date === todayStr()))

function shift(n: number) {
  let { y, m } = cursor.value
  m += n
  if (m < 1) { m = 12; y-- }
  if (m > 12) { m = 1; y++ }
  cursor.value = { y, m }
  load()
}

// ---- 选中日推荐(匿名接口, 默认今天) ----
const picked = ref('')
const movie = ref<CalendarOfDay | null>(null)
const book = ref<CalendarOfDay | null>(null)
const recLoading = ref(false)

async function pick(date: string) {
  if (picked.value === date) { picked.value = ''; return }
  picked.value = date
  recLoading.value = true
  try {
    const [mv, bk] = await Promise.all([api.calendarMovie(date), api.calendarBook(date)])
    movie.value = mv; book.value = bk
  } catch { movie.value = null; book.value = null }
  finally { recLoading.value = false }
}

async function load() {
  if (!isLoggedIn.value) return
  try { days.value = await api.memberSignInCalendar(monthKey.value) }
  catch { days.value = [] }
  loadMemberAssets()
}

// ---- 补签: 卡余额/积分来自会员信息 ----
const makeupCards = ref(0)
const points = ref(0)
async function loadMemberAssets() {
  try {
    const m = await api.memberInfo()
    makeupCards.value = m?.makeupCards ?? 0
    points.value = m?.points ?? 0
  } catch { /* 会话失效由 api 层清理 */ }
}

// 选中日为本月内、今天之前、未签到 → 可补签
const canMakeUp = computed(() => {
  if (!isLoggedIn.value || !picked.value || !isCurrentMonth.value) return false
  return picked.value < todayStr() && !days.value.some(d => d.date === picked.value)
})

const mkShow = ref(false)
const mkBusy = ref(false)
const exChanging = ref(false)
function openMakeUp() {
  loadMemberAssets()
  mkShow.value = true
}

async function doMakeUp() {
  if (!makeupCards.value) { showToast('补签卡不足, 可先兑换或购买'); return }
  mkBusy.value = true
  try {
    const r: any = await api.memberSignInMakeup(picked.value)
    showToast(`补签成功, 连签恢复 ${r?.continuousDays ?? '-'} 天`)
    mkShow.value = false
    await load()
    emit('signed')
  } catch (e: any) {
    showToast(e?.message || '补签失败')
    mkShow.value = false
  } finally { mkBusy.value = false }
}

async function doExchange() {
  exChanging.value = true
  try {
    const r = await api.memberMakeupExchange()
    showToast(`兑换成功, 补签卡 ${r.makeupCards} 张(消耗 ${r.costPoints} 积分)`)
    makeupCards.value = r.makeupCards
    points.value = r.pointsBalance
  } catch (e: any) { showToast(e?.message || '兑换失败') }
  finally { exChanging.value = false }
}

function gotoBuyCard() {
  mkShow.value = false
  navigateTo('/product/sp_virtual_makeup_card')
}

async function doSignIn() {
  signing.value = true
  try {
    const r: any = await api.memberSignIn()
    showToast(`签到成功 +${r?.pointsGain ?? 0} 积分`)
    await load()
    emit('signed')
  } catch (e: any) { showToast(e?.message || '签到失败') }
  finally { signing.value = false }
}

watch(isLoggedIn, v => { if (v) load() }, { immediate: true })
onMounted(() => { load(); pick(todayStr()) })
</script>

<style scoped>
.sc-head { display: flex; align-items: center; gap: 10px; }
.sc-moon { font-size: 14px; font-weight: 600; color: rgba(0, 0, 0, 0.88); }
.sc-moon-btn { font-size: 16px; color: rgba(0, 0, 0, 0.4); padding: 4px; cursor: pointer; }
.sc-grow { flex: 1; }
.sc-tip { font-size: 11px; color: rgba(0, 0, 0, 0.6); margin-top: 8px; text-align: center; }
.rec-block { margin-top: 10px; border-top: 1px dashed rgba(0, 0, 0, 0.08); padding-top: 8px; display: flex; flex-direction: column; gap: 8px; }
.rec-loading { text-align: center; }
.rec-row { display: flex; align-items: center; gap: 8px; }
.rec-ico { font-size: 20px; color: #1677ff; flex: none; }
.rec-mid { flex: 1; min-width: 0; }
.rec-title { font-size: 13px; font-weight: 600; color: rgba(0, 0, 0, 0.88); }
.rec-sub { font-size: 11px; color: rgba(0, 0, 0, 0.6); display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; }
.rec-score { flex: none; font-size: 13px; font-weight: 700; color: #faad14; }

/* 补签 */
.cal-dot--makeup { background: #ff6a00 !important; opacity: 0.85; }
.mk-entry {
  display: flex; align-items: center; justify-content: space-between;
  background: #fff7f0; border: 1px solid #ffe3c8; border-radius: 10px;
  padding: 6px 10px; margin-top: 8px;
}
.mke-txt { font-size: 12px; color: #b25a1b; }
.mk-body { padding: 14px 18px 18px; }
.mk-date { font-size: 14px; font-weight: 700; color: rgba(0, 0, 0, 0.88); }
.mk-line { font-size: 13px; color: rgba(0, 0, 0, 0.65); margin-top: 8px; }
.mk-line b { color: #ff6a00; }
.mk-note { font-size: 11px; color: rgba(0, 0, 0, 0.45); margin-top: 6px; line-height: 1.5; }
.mk-acts { display: flex; gap: 10px; margin-top: 12px; }
</style>
