<template>
  <ClientOnly>
    <div class="cal-root" :class="skinClass" :style="skinVars">
      <!-- ===== 顶部工具条 ===== -->
      <header class="cal-topbar">
        <div class="cal-brand">
          <span class="cal-logo">📅</span>
          <span class="cal-title">沐历 · 公共挂历</span>
        </div>
        <div class="cal-tools">
          <div class="cal-skins">
            <button
              v-for="s in skins" :key="s.key"
              class="skin-dot" :class="{ active: skin === s.key }"
              :style="{ background: s.dot }" :title="s.name"
              @click="setSkin(s.key)"
            />
          </div>
          <button v-if="!isLoggedIn" class="cal-btn primary" @click="goLogin">登录</button>
          <template v-else>
            <button class="cal-btn ghost" @click="navigateTo('/user')">{{ maskAccount(name) }}</button>
            <button class="cal-btn ghost" @click="doLogout">退出</button>
          </template>
        </div>
      </header>

      <main class="cal-main">
        <!-- ===== 左：大号时钟 + 农历信息 ===== -->
        <section class="cal-clockpane">
          <div class="cal-clock">{{ clock }}</div>
          <div class="cal-goday">{{ sel.y }} 年 {{ sel.m }} 月 {{ sel.d }} 日 · {{ weekName }}</div>
          <div class="cal-lunar">{{ primaryLine }}</div>
          <div class="cal-badges">
            <span class="badge">生肖 {{ lunar.zodiac }}</span>
            <span class="badge">星座 {{ lunar.constellation }}</span>
            <span class="badge">月相 {{ lunar.moonPhase }}</span>
            <span class="badge term" v-if="lunar.term">节气 · {{ lunar.term }}</span>
            <span class="badge fest" v-for="f in lunar.festivals" :key="f">{{ f }}</span>
            <span class="badge fest" v-if="calMode === 'buddhist'" v-for="f in lunar.fotoFestivals" :key="'foto' + f">{{ f }}</span>
            <span class="badge fest" v-if="calMode === 'taoist'" v-for="f in lunar.taoFestivals" :key="'tao' + f">{{ f }}</span>
            <span class="badge holiday" v-if="lunar.holiday">{{ lunar.holiday }}</span>
          </div>

          <!-- ===== 月历 ===== -->
          <div class="cal-grid-head">
            <button class="cal-nav" @click="shiftMonth(-1)">‹</button>
            <span class="cal-ym">{{ view.y }} 年 {{ view.m }} 月</span>
            <button class="cal-nav" @click="shiftMonth(1)">›</button>
            <button class="cal-btn tiny ghost" @click="goToday">今天</button>
            <div class="cal-modes">
              <button
                v-for="md in modes" :key="md.key"
                class="mode-btn" :class="{ on: calMode === md.key }" :title="md.tip"
                @click="setMode(md.key)"
              >{{ md.name }}</button>
            </div>
          </div>
          <div class="cal-weekbar">
            <span v-for="w in weekLabels" :key="w">{{ w }}</span>
          </div>
          <div class="cal-grid">
            <div
              v-for="cell in cells" :key="cell.key"
              class="cal-cell"
              :class="{ mute: !cell.inMonth, today: cell.isToday, sel: cell.isSelected, weekend: cell.weekend }"
              @click="selectDay(cell)"
            >
              <div class="cell-solar">{{ cell.day }}</div>
              <div class="cell-lunar" :class="{ first: cell.subName === cell.subMonth }">{{ cell.subName }}</div>
              <div class="cell-marks">
                <i v-if="cell.term" class="mk mk-term" :title="cell.term">{{ cell.term.charAt(0) }}</i>
                <i v-if="cell.festival" class="mk mk-fest" :title="cell.festival">福</i>
                <i v-if="cell.reminders" class="mk mk-rem" :title="`${cell.reminders} 条提醒`">●</i>
              </div>
            </div>
          </div>
        </section>

        <!-- ===== 右：推荐 + 提醒 ===== -->
        <aside class="cal-side">
          <div class="cal-card">
            <div class="card-h"><span class="tag movie">电影</span> 今日推荐</div>
            <div v-if="movieLoading" class="card-loading">加载中…</div>
            <template v-else>
              <div v-for="m in movieView?.movies || []" :key="'m' + m.rankNo" class="rec">
                <div class="rec-title">
                  <a :href="m.doubanUrl" target="_blank" rel="noopener">{{ m.movieName }}</a>
                  <span class="score" v-if="m.doubanScore">★ {{ m.doubanScore }}</span>
                </div>
                <div class="rec-sub">{{ m.director }}<template v-if="m.region"> · {{ m.region }}</template> · {{ m.firstReleaseDate }}</div>
                <div class="rec-copy">{{ m.calendarCopy || m.summary }}</div>
                <div class="rec-anniv" v-if="m.anniversaryYears">{{ m.anniversaryYears }} 周年</div>
              </div>
              <div class="card-mode">{{ movieView?.message }}</div>
            </template>
          </div>

          <div class="cal-card">
            <div class="card-h"><span class="tag book">图书</span> 今日推荐</div>
            <div v-if="bookLoading" class="card-loading">加载中…</div>
            <template v-else>
              <div v-for="b in bookView?.books || []" :key="'b' + b.rankNo" class="rec">
                <div class="rec-title">
                  <a :href="b.doubanUrl" target="_blank" rel="noopener">{{ b.bookName }}</a>
                  <span class="score" v-if="b.doubanScore">★ {{ b.doubanScore }}</span>
                </div>
                <div class="rec-sub">{{ b.author }}<template v-if="b.region"> · {{ b.region }}</template> · {{ b.firstPublishDate }}</div>
                <div class="rec-copy">{{ b.calendarCopy || b.summary }}</div>
                <div class="rec-anniv" v-if="b.anniversaryYears">{{ b.anniversaryYears }} 周年</div>
              </div>
              <div class="card-mode">{{ bookView?.message }}</div>
            </template>
          </div>

          <div class="cal-card">
            <div class="card-h">
              <span class="tag rem">提醒</span> 我的日程
              <button v-if="isLoggedIn" class="cal-btn tiny primary" @click="openCreate">＋ 新增</button>
            </div>
            <div v-if="!isLoggedIn" class="card-login-tip">
              <a class="link" @click="goLogin">登录 / 注册</a> 后可为任意日期自定义提醒时间。
            </div>
            <div v-else-if="!dayReminders.length" class="card-empty">这一天还没有提醒</div>
            <ul v-else class="rem-list">
              <li v-for="r in dayReminders" :key="r.id" class="rem-item" :class="{ done: r.done === 1 }">
                <label class="rem-check">
                  <input type="checkbox" :checked="r.done === 1" @change="toggle(r)" />
                </label>
                <div class="rem-body">
                  <div class="rem-title">
                    <i class="rem-color" :style="{ background: r.color || 'var(--cal-accent)' }" />
                    {{ r.title }}
                    <span class="rem-time" v-if="r.remindTime">{{ fmtTime(r.remindTime) }}</span>
                    <span class="rem-repeat" v-if="r.repeatType && r.repeatType !== 'NONE'">{{ repeatName(r.repeatType) }}</span>
                  </div>
                  <div class="rem-content" v-if="r.content">{{ r.content }}</div>
                </div>
                <div class="rem-ops">
                  <button class="op" @click="openEdit(r)">编辑</button>
                  <button class="op danger" @click="remove(r)">删除</button>
                </div>
              </li>
            </ul>
          </div>
        </aside>
      </main>

      <!-- ===== 提醒编辑弹窗(Vant 化) ===== -->
      <van-dialog
        v-model:show="dialogVisible" :title="editing ? '编辑提醒' : '新增提醒'"
        show-cancel-button confirm-button-text="保存" @confirm="submitForm"
      >
        <div class="rem-form">
          <van-field v-model="form.title" label="标题" maxlength="60" placeholder="要提醒我什么？" />
          <van-field
            :model-value="form.remindDate" label="日期" readonly is-link
            placeholder="选择日期" @click="calShow = true"
          />
          <van-field v-model="form.remindTime" label="时间" placeholder="HH:mm, 可选" maxlength="5" />
          <van-field label="重复">
            <template #input>
              <div class="rep-opts">
                <button
                  v-for="(label, val) in repeatMap" :key="val"
                  class="rep-btn" :class="{ on: form.repeatType === val }"
                  @click="form.repeatType = val as ReminderRepeat"
                >{{ label }}</button>
              </div>
            </template>
          </van-field>
          <van-field label="颜色">
            <template #input>
              <div class="color-opts">
                <button
                  v-for="c in presetColors" :key="c"
                  class="color-dot" :class="{ on: form.color === c }"
                  :style="{ background: c }" @click="form.color = c"
                />
              </div>
            </template>
          </van-field>
          <van-field v-model="form.content" label="备注" type="textarea" rows="2" maxlength="200" show-word-limit placeholder="补充说明（可选）" />
        </div>
      </van-dialog>

      <!-- 日期选择: poppable=false 才能在自控 popup 内平铺渲染 -->
      <van-popup v-model:show="calShow" position="bottom" round :style="{ height: '60%' }">
        <van-calendar :poppable="false" :show-confirm="false" :min-date="calMinDate" :max-date="calMaxDate" @confirm="onPickDate" />
      </van-popup>

      <AppTabBar />
    </div>
    <template #fallback>
      <div class="cal-fallback"><van-loading type="spinner" vertical>挂历加载中…</van-loading></div>
    </template>
  </ClientOnly>
</template>

<script setup lang="ts">
// 公共挂历页: 由 apps/admin views/calendar/Calendar.vue 迁移而来。
// 差异: Element Plus → Vant; localStorage 会员态 → cookie(useMemberSession);
// calendarApi(core axios) → useApi($fetch, authHeader 自动带 member token)。
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { showConfirmDialog, showToast } from 'vant'
import { navigateTo } from '#app'
import { maskAccount } from '~/utils/fmt'
import type { CalendarReminder, ReminderCommand, ReminderRepeat } from '@matecloud/core'
import type { CalendarOfDay } from '~/composables/useApi'
import { SolarDay, LegalHoliday } from 'tyme4ts'
import { Solar as LnSolar } from 'lunar-javascript'

useSeoMeta({ title: '公共挂历 · 沐历 | 公文库', robots: 'noindex' })

const api = useApi()
const { isLoggedIn, name, clear } = useMemberSession()

function goLogin() {
  navigateTo('/login?redirect=' + encodeURIComponent('/calendar'))
}
async function doLogout() {
  try { await api.memberLogout() } catch { /* 会话已失效也继续本地清理 */ }
  clear()
  reminders.value = []
  buildDayCount([])
  showToast('已退出登录')
}

// ── 时钟 ──
const clock = ref('')
let timer: ReturnType<typeof setInterval> | undefined
function tick() {
  const n = new Date()
  clock.value = [n.getHours(), n.getMinutes(), n.getSeconds()]
    .map((x) => String(x).padStart(2, '0')).join(':')
}

// ── 皮肤(SSR 无 localStorage, 客户端 onMounted 恢复) ──
const skins = [
  { key: 'dawn', name: '破晓', dot: 'linear-gradient(135deg,#ffd6a5,#ff8fab)' },
  { key: 'forest', name: '山林', dot: 'linear-gradient(135deg,#95d5b2,#2d6a4f)' },
  { key: 'ocean', name: '深海', dot: 'linear-gradient(135deg,#90e0ef,#0077b6)' },
  { key: 'dusk', name: '暮色', dot: 'linear-gradient(135deg,#b79cf7,#5b21b6)' },
  { key: 'plain', name: '素白', dot: 'linear-gradient(135deg,#f8f9fa,#ced4da)' },
]
const skin = ref('dawn')
const skinClass = computed(() => `skin-${skin.value}`)
const skinVars = computed(() => ({ '--cal-accent': accentOf(skin.value) }))
function accentOf(s: string) {
  return ({ dawn: '#e06a8b', forest: '#2d6a4f', ocean: '#0077b6', dusk: '#6d28d9', plain: '#495057' } as Record<string, string>)[s] || '#e06a8b'
}
function setSkin(k: string) {
  skin.value = k
  localStorage.setItem('mate_calendar_skin', k)
}

// ── 日期选择 ──
const weekLabels = ['日', '一', '二', '三', '四', '五', '六']
const today = new Date()
const sel = reactive({ y: today.getFullYear(), m: today.getMonth() + 1, d: today.getDate() })
const view = reactive({ y: today.getFullYear(), m: today.getMonth() + 1 })

// ── tyme 计算（选中日详情）──
function safe(fn: () => string, fb = ''): string {
  try { return fn() || fb } catch { return fb }
}
const lunar = reactive({ yearGz: '', monthName: '', dayName: '', lunarLine: '', tibetanLine: '', hijriLine: '', buddhistLine: '', taoistLine: '', zodiac: '', constellation: '', moonPhase: '', term: '', festivals: [] as string[], fotoFestivals: [] as string[], taoFestivals: [] as string[], holiday: '' })

// ── 历法切换（公历/农历/藏历/回历/佛历/道历）──
const modes = [
  { key: 'solar', name: '阳历', tip: '阳历(公历)日期 + 当年第几天' },
  { key: 'lunar', name: '阴历', tip: '阴历(农历)日期' },
  { key: 'tibetan', name: '藏历', tip: '藏历(饶迥)日期' },
  { key: 'hijri', name: '回历', tip: '回历(希吉来历)日期' },
  { key: 'buddhist', name: '佛历', tip: '佛历(释迦牟尼佛诞纪年, lunar 库 Foto)' },
  { key: 'taoist', name: '道历', tip: '道历(黄帝纪元, lunar 库 Tao)' },
] as const
type ModeKey = typeof modes[number]['key']
const calMode = ref<ModeKey>('lunar')
function setMode(k: ModeKey) {
  calMode.value = k
  localStorage.setItem('mate_calendar_mode', k)
}

// tyme4ts 内置公历节日仅 10 个, 补充常见纪念日/节日(m 月-d 日)
const EXTRA_FESTIVALS: Record<string, string> = {
  '2-14': '情人节', '5-12': '国际护士节', '7-1': '香港回归纪念日',
  '12-13': '南京大屠杀死难者国家公祭日', '12-20': '澳门回归纪念日', '12-25': '圣诞节',
}

function festivalsOf(y: number, m: number, d: number): string[] {
  const out: string[] = []
  try {
    const sd = SolarDay.fromYmd(y, m, d)
    const sf = sd.getFestival()
    if (sf) out.push(sf.getName())
    const lf = sd.getLunarDay().getFestival()
    if (lf) out.push(lf.getName())
    const ex = EXTRA_FESTIVALS[`${m}-${d}`]
    if (ex && !out.includes(ex)) out.push(ex)
    // 浮动节日: 母亲节(5月第2个周日) / 父亲节(6月第3个周日)
    const dow = new Date(y, m - 1, d).getDay()
    if (dow === 0) {
      if (m === 5 && d >= 8 && d <= 14) out.push('母亲节')
      if (m === 6 && d >= 15 && d <= 21) out.push('父亲节')
    }
  } catch { /* ignore */ }
  return out
}

function computeLunar() {
  try {
    const sd = SolarDay.fromYmd(sel.y, sel.m, sel.d)
    const ld = sd.getLunarDay()
    const yc = ld.getYearSixtyCycle()
    lunar.yearGz = safe(() => yc.getName())
    lunar.monthName = safe(() => ld.getLunarMonth().getName())
    lunar.dayName = safe(() => ld.getName())
    lunar.lunarLine = safe(() => ld.toString())
    lunar.tibetanLine = safe(() => sd.getRabByungDay().toString())
    lunar.hijriLine = safe(() => sd.getHijriDay().toString())
    // 佛历/道历: 用 lunar-javascript 正统实现(月日同农历, 另具体系纪年与节日)
    try {
      const ln = LnSolar.fromYmd(sel.y, sel.m, sel.d).getLunar()
      const foto = ln.getFoto()
      const tao = ln.getTao()
      lunar.buddhistLine = foto.toString()
      lunar.taoistLine = tao.toString()
      lunar.fotoFestivals = [...foto.getFestivals(), ...foto.getOtherFestivals()]
      lunar.taoFestivals = tao.getFestivals()
    } catch { lunar.buddhistLine = ''; lunar.taoistLine = ''; lunar.fotoFestivals = []; lunar.taoFestivals = [] }
    lunar.zodiac = safe(() => yc.getEarthBranch().getZodiac().getName())
    lunar.constellation = safe(() => sd.getConstellation().getName())
    lunar.moonPhase = safe(() => sd.getPhase().getName())
    // 精确到当日才显示节气
    const term = sd.getTerm()
    lunar.term = (term.getSolarDay().getCompareIndex() === sd.getCompareIndex()) ? safe(() => term.getName()) : ''
    lunar.festivals = festivalsOf(sel.y, sel.m, sel.d)
    const lh = LegalHoliday.fromYmd(sel.y, sel.m, sel.d)
    lunar.holiday = lh ? safe(() => `${lh.getName()}${lh.isWork() ? '（班）' : '（休）'}`) : ''
  } catch { /* keep old */ }
}

// 选中日主信息行: 随历法模式切换; 公历模式额外展示当年天数/周数
const primaryLine = computed(() => {
  switch (calMode.value) {
    case 'solar': {
      const sd = SolarDay.fromYmd(sel.y, sel.m, sel.d)
      const doy = safe(() => String(sd.getIndexInYear()))
      const wk = safe(() => String(sd.getSolarWeek(1).getIndexInYear()))
      return `第${doy}天 · 第${wk}周`
    }
    case 'tibetan': return lunar.tibetanLine ? `藏历 ${lunar.tibetanLine}` : ''
    case 'hijri': return lunar.hijriLine ? `回历 ${lunar.hijriLine}` : ''
    case 'buddhist': return lunar.buddhistLine ? `佛历 ${lunar.buddhistLine}` : ''
    case 'taoist': return lunar.taoistLine ? `道历 ${lunar.taoistLine}` : ''
    default: return lunar.lunarLine || `农历 ${lunar.yearGz}年${lunar.monthName}${lunar.dayName}`
  }
})

const weekName = computed(() => '星期' + weekLabels[new Date(sel.y, sel.m - 1, sel.d).getDay()])

// ── 月历格子 ──
interface Cell { key: string; y: number; m: number; d: number; day: number; inMonth: boolean; isToday: boolean; isSelected: boolean; weekend: boolean; subName: string; subMonth: string; term: string; festival: string; reminders: number }
const remDatesByDay = ref<Record<string, number>>({})

const cells = computed<Cell[]>(() => {
  const first = new Date(view.y, view.m - 1, 1)
  const startOffset = first.getDay()
  const total = new Date(view.y, view.m, 0).getDate()
  const arr: Cell[] = []
  const prevTail = new Date(view.y, view.m - 2, 0).getDate()
  for (let i = 0; i < startOffset; i++) {
    const d = prevTail - startOffset + 1 + i
    arr.push(makeCell(view.y, view.m - 1, d, false))
  }
  for (let d = 1; d <= total; d++) arr.push(makeCell(view.y, view.m, d, true))
  while (arr.length % 7 !== 0) {
    const last = arr[arr.length - 1]
    arr.push(makeCell(last.m >= 12 ? last.y + 1 : last.y, last.m >= 12 ? 1 : last.m + 1, last.d + 1, false))
  }
  return arr
})

function makeCell(y: number, m: number, d: number, inMonth: boolean): Cell {
  const nd = new Date(y, m - 1, d)
  const key = `${nd.getFullYear()}-${pad(nd.getMonth() + 1)}-${pad(nd.getDate())}`
  let subName = '', subMonth = '', term = '', festival = ''
  try {
    const sd = SolarDay.fromYmd(nd.getFullYear(), nd.getMonth() + 1, nd.getDate())
    // 角标副文案随历法模式: 公历=星期, 农历/藏历/回历=日名(月首显示月名)
    if (calMode.value === 'solar') {
      subName = safe(() => '周' + sd.getWeek().getName())
      subMonth = ''
    } else if (calMode.value === 'tibetan') {
      const rd = sd.getRabByungDay()
      subMonth = safe(() => rd.getRabByungMonth().getName())
      subName = safe(() => rd.getName())
      if (subName === '初一') subName = subMonth
    } else if (calMode.value === 'hijri') {
      const hd = sd.getHijriDay()
      subMonth = safe(() => hd.getHijriMonth().getName())
      subName = safe(() => hd.getName())
      if (subName === '1日') subName = subMonth
    } else if (calMode.value === 'buddhist' || calMode.value === 'taoist') {
      // 佛历/道历月日同农历, 用 lunar 库月日名(冬月/腊月等惯用叫法), 月首显示月名
      try {
        const ln = LnSolar.fromYmd(nd.getFullYear(), nd.getMonth() + 1, nd.getDate()).getLunar()
        subMonth = ln.getMonthInChinese() + '月'
        subName = ln.getDayInChinese()
        if (subName === '初一') subName = subMonth
      } catch { /* ignore */ }
    } else {
      const ld = sd.getLunarDay()
      subMonth = safe(() => ld.getLunarMonth().getName())
      subName = safe(() => ld.getName())
      if (subName === '初一') subName = subMonth
    }
    const t = sd.getTerm()
    term = (t.getSolarDay().getCompareIndex() === sd.getCompareIndex()) ? safe(() => t.getName()) : ''
    const fs = festivalsOf(nd.getFullYear(), nd.getMonth() + 1, nd.getDate())
    festival = fs[0] || ''
  } catch { /* ignore */ }
  return {
    key, y: nd.getFullYear(), m: nd.getMonth() + 1, d: nd.getDate(), day: nd.getDate(), inMonth,
    isToday: key === todayKey(), isSelected: key === selKey(),
    weekend: nd.getDay() === 0 || nd.getDay() === 6,
    subName, subMonth, term, festival,
    reminders: remDatesByDay.value[key] || 0,
  }
}

function pad(n: number) { return String(n).padStart(2, '0') }
function todayKey() { const n = new Date(); return `${n.getFullYear()}-${pad(n.getMonth() + 1)}-${pad(n.getDate())}` }
function selKey() { return `${sel.y}-${pad(sel.m)}-${pad(sel.d)}` }

function selectDay(cell: Cell) {
  sel.y = cell.y; sel.m = cell.m; sel.d = cell.d
  view.y = cell.y; view.m = cell.m
  computeLunar(); loadRecommend(); loadMonthReminders()
}
function shiftMonth(n: number) {
  let m = view.m + n, y = view.y
  if (m < 1) { m = 12; y-- } else if (m > 12) { m = 1; y++ }
  view.y = y; view.m = m
  loadMonthReminders()
}
function goToday() {
  const n = new Date()
  sel.y = n.getFullYear(); sel.m = n.getMonth() + 1; sel.d = n.getDate()
  view.y = n.getFullYear(); view.m = n.getMonth() + 1
  computeLunar(); loadRecommend(); loadMonthReminders()
}

// ── 推荐(useApi 已解包 data) ──
const movieView = ref<CalendarOfDay | null>(null)
const bookView = ref<CalendarOfDay | null>(null)
const movieLoading = ref(false)
const bookLoading = ref(false)
async function loadRecommend() {
  const date = selKey()
  movieLoading.value = true; bookLoading.value = true
  try { movieView.value = await api.calendarMovie(date) }
  catch { movieView.value = null; showToast('电影推荐加载失败') }
  finally { movieLoading.value = false }
  try { bookView.value = await api.calendarBook(date) }
  catch { bookView.value = null }
  finally { bookLoading.value = false }
}

// ── 提醒 ──
const reminders = ref<CalendarReminder[]>([])
const repeatMap: Record<ReminderRepeat, string> = { NONE: '不重复', DAILY: '每天', WEEKLY: '每周', MONTHLY: '每月', YEARLY: '每年' }
function repeatName(v: string) { return (repeatMap as Record<string, string>)[v] || v }
const dayReminders = computed(() => reminders.value.filter((r) => r.remindDate === selKey()))

function buildDayCount(list: CalendarReminder[]) {
  const map: Record<string, number> = {}
  for (const r of list) { if (r.remindDate) map[r.remindDate] = (map[r.remindDate] || 0) + 1 }
  remDatesByDay.value = map
}

async function loadMonthReminders() {
  if (!isLoggedIn.value) { reminders.value = []; buildDayCount([]); return }
  try { reminders.value = await api.reminderList(view.y, view.m) || [] }
  catch { reminders.value = [] }
  buildDayCount(reminders.value)
}

// ── 提醒编辑(van-dialog + van-calendar) ──
const dialogVisible = ref(false)
const calShow = ref(false)
const calMinDate = new Date(today.getFullYear() - 1, 0, 1)
const calMaxDate = new Date(today.getFullYear() + 1, 11, 31)
const editing = ref<CalendarReminder | null>(null)
const saving = ref(false)
const presetColors = ['#e06a8b', '#2d6a4f', '#0077b6', '#6d28d9', '#f59e0b', '#ef4444']
// 表单态用纯 string(van-field 不接受 null); 提交时再转 ReminderCommand
interface RemForm { title: string; content: string; remindDate: string; remindTime: string; repeatType: ReminderRepeat; color: string }
const form = reactive<RemForm>({ title: '', content: '', remindDate: selKey(), remindTime: '', repeatType: 'NONE', color: '#e06a8b' })

function onPickDate(d: Date) {
  form.remindDate = `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
  calShow.value = false
}
function openCreate() {
  editing.value = null
  form.title = ''; form.content = ''; form.remindDate = selKey(); form.remindTime = ''; form.repeatType = 'NONE'; form.color = '#e06a8b'
  dialogVisible.value = true
}
function openEdit(r: CalendarReminder) {
  editing.value = r
  form.title = r.title; form.content = r.content || ''; form.remindDate = r.remindDate
  form.remindTime = r.remindTime ? r.remindTime.replace('T', ' ').slice(11, 16) : ''
  form.repeatType = r.repeatType || 'NONE'; form.color = r.color || '#e06a8b'
  dialogVisible.value = true
}
async function submitForm() {
  if (!form.title.trim()) { showToast('请填写标题'); return }
  if (!form.remindDate) { showToast('请选择日期'); return }
  if (form.remindTime && !/^\d{1,2}:\d{2}$/.test(form.remindTime)) { showToast('时间格式为 HH:mm'); return }
  saving.value = true
  try {
    const hhmm = form.remindTime && /^\d{1,2}:\d{2}$/.test(form.remindTime)
      ? `${form.remindDate} ${form.remindTime.padStart(5, '0')}:00` : null
    const payload: ReminderCommand = { title: form.title.trim(), content: form.content || null, remindDate: form.remindDate, remindTime: hhmm, repeatType: form.repeatType || 'NONE', color: form.color || null }
    if (editing.value) await api.reminderUpdate(editing.value.id, payload)
    else await api.reminderCreate(payload)
    showToast('已保存')
    await loadMonthReminders()
  } catch (e: any) { showToast(e?.message || '保存失败') }
  finally { saving.value = false }
}
async function toggle(r: CalendarReminder) {
  try { await api.reminderToggle(r.id); await loadMonthReminders() }
  catch (e: any) { showToast(e?.message || '操作失败') }
}
async function remove(r: CalendarReminder) {
  try {
    await showConfirmDialog({ title: '提示', message: `删除提醒「${r.title}」？` })
    await api.reminderDelete(r.id)
    await loadMonthReminders()
  } catch { /* cancel */ }
}
function fmtTime(t: string) { return t.replace('T', ' ').slice(11, 16) }

// ── 生命周期 ──
onMounted(() => {
  tick(); timer = setInterval(tick, 1000)
  const savedSkin = localStorage.getItem('mate_calendar_skin')
  if (savedSkin) skin.value = savedSkin
  const savedMode = localStorage.getItem('mate_calendar_mode') as ModeKey | null
  if (savedMode) calMode.value = savedMode
  computeLunar(); loadRecommend(); loadMonthReminders()
})
onBeforeUnmount(() => { if (timer) clearInterval(timer) })
watch(isLoggedIn, () => loadMonthReminders())
</script>

<style scoped>
.cal-root {
  --cal-bg1: #1a1a2e; --cal-fg: #eaeaea;
  min-height: 100vh; color: var(--cal-fg);
  background: linear-gradient(135deg, var(--cal-g1), var(--cal-g2));
  background-attachment: fixed; padding: 20px clamp(16px, 4vw, 48px) 80px;
  box-sizing: border-box; font-family: system-ui, -apple-system, "Segoe UI", sans-serif;
  transition: background .5s;
}
.cal-fallback { min-height: 100vh; display: flex; align-items: center; justify-content: center; background: #1a1a2e; }
/* 皮肤变量 */
.skin-dawn  { --cal-g1:#2b1a2e; --cal-g2:#5a2b46; --cal-panel:rgba(255,255,255,.08); --cal-line:rgba(255,255,255,.14); }
.skin-forest{ --cal-g1:#0f2318; --cal-g2:#1f4d38; --cal-panel:rgba(255,255,255,.08); --cal-line:rgba(255,255,255,.14); }
.skin-ocean { --cal-g1:#04212f; --cal-g2:#0a4a6b; --cal-panel:rgba(255,255,255,.08); --cal-line:rgba(255,255,255,.14); }
.skin-dusk  { --cal-g1:#1b1035; --cal-g2:#3d2a6d; --cal-panel:rgba(255,255,255,.08); --cal-line:rgba(255,255,255,.14); }
.skin-plain { --cal-fg:#212529; --cal-g1:#f4f6f8; --cal-g2:#e3e8ee; --cal-panel:rgba(0,0,0,.035); --cal-line:rgba(0,0,0,.10); }

.cal-topbar { display:flex; align-items:center; justify-content:space-between; margin-bottom:14px; }
.cal-brand { display:flex; align-items:center; gap:10px; font-weight:700; font-size:18px; }
.cal-logo { font-size:22px; }
.cal-tools { display:flex; align-items:center; gap:14px; }
.cal-skins { display:flex; gap:8px; margin-right:6px; }
.skin-dot { width:22px; height:22px; border-radius:50%; border:2px solid transparent; cursor:pointer; box-shadow:0 1px 4px rgba(0,0,0,.25); }
.skin-dot.active { border-color:#fff; transform:scale(1.12); }
.cal-btn { border:none; cursor:pointer; border-radius:10px; padding:8px 14px; font-size:14px; transition:.2s; }
.cal-btn.tiny { padding:4px 10px; font-size:12px; border-radius:8px; }
.cal-btn.primary { background:var(--cal-accent); color:#fff; }
.cal-btn.ghost { background:var(--cal-panel); color:var(--cal-fg); border:1px solid var(--cal-line); }
.link { color:var(--cal-accent); cursor:pointer; text-decoration:underline; }

.cal-main { display:grid; grid-template-columns: 1.5fr 1fr; gap:22px; align-items:start; }
@media (max-width: 960px){ .cal-main { grid-template-columns:1fr; } }

.cal-clockpane { display:flex; flex-direction:column; }
.cal-clock { font-size:clamp(56px,9vw,104px); font-weight:800; line-height:1; letter-spacing:4px; font-variant-numeric:tabular-nums; text-shadow:0 4px 24px rgba(0,0,0,.35); }
.cal-goday { font-size:20px; margin-top:8px; opacity:.9; }
.cal-lunar { font-size:18px; margin-top:4px; opacity:.85; }
.cal-badges { display:flex; flex-wrap:wrap; gap:8px; margin:14px 0 18px; }
.badge { background:var(--cal-panel); border:1px solid var(--cal-line); padding:4px 12px; border-radius:999px; font-size:13px; }
.badge.term { color:#7fd1ae; } .badge.fest { color:#ffcf6b; } .badge.holiday { color:#ff9db0; }

.cal-grid-head { display:flex; align-items:center; gap:12px; margin-bottom:8px; flex-wrap:wrap; }
.cal-ym { font-size:16px; font-weight:600; }
.cal-modes { display:flex; gap:6px; margin-left:auto; }
.mode-btn { background:var(--cal-panel); border:1px solid var(--cal-line); color:var(--cal-fg); padding:4px 12px; border-radius:999px; font-size:12px; cursor:pointer; transition:.15s; }
.mode-btn:hover { border-color:var(--cal-accent); }
.mode-btn.on { background:var(--cal-accent); border-color:var(--cal-accent); color:#fff; }
.cal-nav { background:var(--cal-panel); border:1px solid var(--cal-line); color:var(--cal-fg); width:30px; height:30px; border-radius:8px; cursor:pointer; font-size:18px; line-height:1; }
.cal-weekbar { display:grid; grid-template-columns:repeat(7,1fr); text-align:center; font-size:13px; opacity:.7; margin-bottom:6px; }
.cal-grid { display:grid; grid-template-columns:repeat(7,1fr); gap:6px; }
.cal-cell { position:relative; background:var(--cal-panel); border:1px solid var(--cal-line); border-radius:12px; min-height:70px; padding:8px 8px 6px; cursor:pointer; transition:.15s; overflow:hidden; }
.cal-cell:hover { transform:translateY(-2px); border-color:var(--cal-accent); }
.cal-cell.mute { opacity:.4; }
.cal-cell.weekend .cell-solar { color:#ff9db0; }
.cal-cell.today { border-color:var(--cal-accent); box-shadow:0 0 0 1px var(--cal-accent) inset; }
.cal-cell.sel { background:var(--cal-accent); }
.cal-cell.sel .cell-solar, .cal-cell.sel .cell-lunar { color:#fff; }
.cell-solar { font-size:18px; font-weight:700; }
.cell-lunar { font-size:12px; opacity:.8; margin-top:2px; }
.cell-marks { position:absolute; right:6px; bottom:5px; display:flex; gap:3px; }
.mk { font-style:normal; width:16px; height:16px; border-radius:50%; font-size:10px; display:flex; align-items:center; justify-content:center; }
.mk-term { background:rgba(127,209,174,.2); color:#7fd1ae; }
.mk-fest { background:rgba(255,207,107,.2); color:#ffcf6b; }
.mk-rem { color:var(--cal-accent); }

.cal-side { display:flex; flex-direction:column; gap:16px; }
.cal-card { background:var(--cal-panel); border:1px solid var(--cal-line); border-radius:16px; padding:16px; backdrop-filter:blur(6px); }
.card-h { display:flex; align-items:center; gap:8px; font-weight:600; margin-bottom:10px; font-size:15px; }
.card-h .cal-btn { margin-left:auto; }
.tag { font-size:12px; padding:2px 8px; border-radius:6px; color:#fff; }
.tag.movie { background:#e06a8b; } .tag.book { background:#0077b6; } .tag.rem { background:#6d28d9; }
.rec { padding:10px 0; border-top:1px dashed var(--cal-line); }
.rec:first-of-type { border-top:none; }
.rec-title { font-size:16px; font-weight:600; display:flex; align-items:center; gap:8px; }
.rec-title a { color:var(--cal-fg); text-decoration:none; }
.rec-title a:hover { color:var(--cal-accent); }
.score { color:#ffcf6b; font-size:13px; font-weight:700; }
.rec-sub { font-size:12px; opacity:.7; margin:4px 0; }
.rec-copy { font-size:13px; opacity:.9; line-height:1.5; }
.rec-anniv { font-size:12px; color:#7fd1ae; margin-top:4px; }
.card-mode { font-size:12px; opacity:.6; margin-top:8px; text-align:right; }
.card-loading, .card-empty, .card-login-tip { font-size:13px; opacity:.75; padding:8px 0; }

.rem-list { list-style:none; margin:0; padding:0; }
.rem-item { display:flex; align-items:flex-start; gap:8px; padding:8px 0; border-top:1px dashed var(--cal-line); }
.rem-item:first-child { border-top:none; }
.rem-item.done { opacity:.5; }
.rem-item.done .rem-title { text-decoration:line-through; }
.rem-check input { width:16px; height:16px; margin-top:2px; cursor:pointer; }
.rem-body { flex:1; }
.rem-title { font-size:14px; display:flex; align-items:center; gap:6px; flex-wrap:wrap; }
.rem-color { width:8px; height:8px; border-radius:50%; display:inline-block; }
.rem-time { font-size:12px; color:var(--cal-accent); }
.rem-repeat { font-size:11px; background:var(--cal-panel); border-radius:4px; padding:1px 5px; }
.rem-content { font-size:12px; opacity:.7; margin-top:2px; }
.rem-ops { display:flex; gap:6px; }
.op { background:none; border:none; color:var(--cal-fg); opacity:.7; cursor:pointer; font-size:12px; }
.op:hover { opacity:1; } .op.danger { color:#ff9db0; }

/* 提醒弹窗表单(van-dialog 内为浅色面板) */
.rem-form { padding:8px 4px 16px; }
.rep-opts { display:flex; flex-wrap:wrap; gap:6px; }
.rep-btn { border:1px solid #dcdee0; background:#fff; color:#646566; border-radius:999px; padding:3px 10px; font-size:12px; cursor:pointer; }
.rep-btn.on { background:#1677ff; border-color:#1677ff; color:#fff; }
.color-opts { display:flex; gap:8px; }
.color-dot { width:22px; height:22px; border-radius:50%; border:2px solid transparent; cursor:pointer; }
.color-dot.on { border-color:#323233; transform:scale(1.15); }
</style>
