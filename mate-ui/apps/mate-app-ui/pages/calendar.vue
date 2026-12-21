<template>
  <ClientOnly>
    <div class="cal-root">
      <!-- ===== 顶部工具条 ===== -->
      <header class="cal-topbar">
        <div class="cal-tools">
          <button class="cal-btn ghost" @click="bgOpen = true">🖼 背景</button>
          <button v-if="!isLoggedIn" class="cal-btn primary" @click="goLogin">登录</button>
          <template v-else>
            <button class="cal-btn ghost" @click="navigateTo('/user')">{{ maskAccount(name) }}</button>
            <button class="cal-btn ghost" @click="doLogout">退出</button>
          </template>
        </div>
      </header>

      <main class="cal-stage">
        <!-- 左列: 今日详情 + 日历海报 -->
        <div class="cal-col-main">
        <!-- ===== 今日详情(置顶常驻, 不折叠) ===== -->
        <section class="cal-detail">
          <div class="cd-head">今日详情 · 农历 / 历法</div>
          <div class="det-clock">{{ clock }}</div>
          <div class="det-goday">{{ sel.y }} 年 {{ sel.m }} 月 {{ sel.d }} 日 · {{ weekName }}</div>
          <div class="det-lunar">{{ primaryLine }}</div>
          <div class="det-badges">
            <span class="badge">生肖 {{ lunar.zodiac }}</span>
            <span class="badge">星座 {{ lunar.constellation }}</span>
            <span class="badge">月相 {{ lunar.moonPhase }}</span>
            <span class="badge term" v-if="lunar.term">节气 · {{ lunar.term }}</span>
            <span class="badge fest" v-for="f in lunar.festivals" :key="f">{{ f }}</span>
            <span class="badge fest" v-if="calMode === 'buddhist'" v-for="f in lunar.fotoFestivals" :key="'foto' + f">{{ f }}</span>
            <span class="badge fest" v-if="calMode === 'taoist'" v-for="f in lunar.taoFestivals" :key="'tao' + f">{{ f }}</span>
            <span class="badge holiday" v-if="lunar.holiday">{{ lunar.holiday }}</span>
          </div>
          <div class="det-modes">
            <button
              v-for="md in modes" :key="md.key"
              class="mode-btn" :class="{ on: calMode === md.key }" :title="md.tip"
              @click="setMode(md.key)"
            >{{ md.name }}</button>
          </div>
        </section>

        <!-- ===== 日历海报主视觉 ===== -->
        <section class="poster">
          <!-- 海报头图: 选中的壁纸融入海报顶部, 消除背景与日历的割裂感 -->
          <div class="poster-hero" :class="{ plain: !bgUrl }" :style="heroStyle">
            <div class="hero-veil" />
            <div class="ribbon">
              <span class="ribbon-y">{{ view.y }} 年</span>
              <span class="ribbon-m">{{ view.m }} 月</span>
            </div>
            <div class="poster-nav">
              <button class="pn-btn" title="上月" @click="shiftMonth(-1)">‹</button>
              <button class="pn-today" @click="goToday">今天</button>
              <button class="pn-btn" title="下月" @click="shiftMonth(1)">›</button>
            </div>
          </div>

          <!-- 日历主体 -->
          <div class="poster-body">
            <div class="weekbar">
              <span v-for="w in weekLabels" :key="w" :class="{ wk: w === '六' || w === '日' }">{{ w }}</span>
            </div>

            <div class="grid">
              <div
                v-for="cell in cells" :key="cell.key"
                class="cell"
                :class="{
                  mute: !cell.inMonth, weekend: cell.weekend,
                  rest: cell.holiday === '休', work: cell.holiday === '班',
                  today: cell.isToday, sel: cell.isSelected,
                }"
                @click="selectDay(cell)"
              >
                <i v-if="cell.holiday" class="hb" :class="cell.holiday === '休' ? 'hb-rest' : 'hb-work'">{{ cell.holiday }}</i>
                <i v-if="cell.corner" class="corner" :class="'corner-' + cell.cornerKind">{{ cell.corner }}</i>
                <div class="c-day"><span>{{ cell.day }}</span></div>
                <div class="c-lunar" :title="cell.subName">{{ cell.subName }}</div>
                <div v-if="cell.subLabel" class="c-sub" :class="'k-' + cell.subKind" :title="cell.subLabel">{{ cell.subLabel }}</div>
                <i v-if="cell.reminders" class="c-rem" :title="`${cell.reminders} 条提醒`">●</i>
              </div>
            </div>

            <!-- 节假日筛选 -->
            <div class="cal-filters">
              <button
                v-for="f in filters" :key="f.key"
                class="cf-btn" :class="{ on: filterKind === f.key }"
                @click="filterKind = f.key"
              >{{ f.name }}</button>
            </div>

            <!-- 本月节假日 / 节气一览 -->
            <div v-if="monthHolidays.length" class="holiday-strip">
              <span class="hs-label">{{ filterKind === 'all' ? '本月节假日' : '本月' + kindName(filterKind) }}</span>
              <div class="hs-chips">
                <span v-for="h in monthHolidays" :key="h.key" class="hs-chip" :class="'k-' + h.kind">
                  <b>{{ h.m }}/{{ h.d }}</b>{{ h.label }}
                </span>
              </div>
            </div>

            <div class="cal-legend">
              <span><i class="lg-dot rest" />法定节假日</span>
              <span><i class="lg-dot work" />调休上班</span>
              <span><i class="lg-txt fest">节</i>节日 / 纪念日</span>
              <span><i class="lg-txt term">节</i>二十四节气</span>
            </div>

            <!-- 节假日倒计时(低调提示, 置底) -->
            <div v-if="nextEvent" class="countdown" @click="jumpTo(nextEvent)">
              <span class="cd-ico">🕐</span>
              <span class="cd-text">
                <template v-if="nextEvent.days === 0">今天 · {{ nextEvent.label }}</template>
                <template v-else>距离 {{ nextEvent.y }}年{{ nextEvent.label }} 还有 {{ nextEvent.days }} 天</template>
              </span>
            </div>
          </div>
        </section>
        </div>

        <!-- ===== 功能折叠区(右列: 提醒 / 推荐) ===== -->
        <section class="cal-panels">
          <van-collapse v-model="activePanels" accordion-icon-position="left">
            <!-- 今日推荐 -->
            <van-collapse-item title="今日推荐 · 电影 / 图书" name="rec">
              <div class="rec-block">
                <div class="rec-h"><span class="tag movie">电影</span></div>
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
              <div class="rec-block">
                <div class="rec-h"><span class="tag book">图书</span></div>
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
            </van-collapse-item>

            <!-- 我的提醒 -->
            <van-collapse-item title="我的提醒" name="rem">
              <div class="rem-head">
                <span class="rem-day">{{ sel.y }}-{{ pad(sel.m) }}-{{ pad(sel.d) }}</span>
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
            </van-collapse-item>
          </van-collapse>
        </section>
      </main>

      <!-- ===== 背景选择弹层(复用 CMS 壁纸) ===== -->
      <van-popup v-model:show="bgOpen" position="bottom" round :style="{ maxHeight: '70%' }">
        <div class="bg-sheet">
          <div class="bg-sheet-h">更换背景</div>
          <div class="bg-grid">
            <button class="bg-item plain" :class="{ on: selectedWpId === 'plain' }" @click="pickWp('plain')">
              <span class="bg-plain-thumb" />
              <span class="bg-name">素色</span>
            </button>
            <button
              v-for="w in wallpapers || []" :key="w.id"
              class="bg-item" :class="{ on: selectedWpId === w.id }"
              @click="pickWp(w.id)"
            >
              <img :src="w.url" :alt="w.name" loading="lazy" />
              <span class="bg-name">{{ w.name }}</span>
            </button>
          </div>
        </div>
      </van-popup>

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
    </div>
    <template #fallback>
      <div class="cal-fallback"><van-loading type="spinner" vertical>挂历加载中…</van-loading></div>
    </template>
  </ClientOnly>
</template>

<script setup lang="ts">
// 公共挂历页: 竖版"日历海报"主视觉 + 可换背景(复用 CMS 壁纸) + 功能折叠区。
// 时钟/农历详情/推荐/提醒 收进月历下方的 van-collapse, 保留全部既有逻辑。
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { showConfirmDialog, showToast } from 'vant'
import { navigateTo } from '#app'
import { maskAccount } from '~/utils/fmt'
import type { CalendarReminder, ReminderCommand, ReminderRepeat, CmsWallpaper } from '@matecloud/core'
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

// ── 背景(复用 CMS 壁纸, 客户端持久化) ──
const { data: wallpapers } = await useAsyncData('cms-wallpapers-cal', () => api.cmsWallpapers().catch(() => [] as CmsWallpaper[]))
const WP_KEY = 'mate_calendar_wallpaper'
const selectedWpId = ref('plain')
const bgOpen = ref(false)
const bgUrl = computed(() => {
  if (!selectedWpId.value || selectedWpId.value === 'plain') return ''
  const hit = (wallpapers.value || []).find((w) => w.id === selectedWpId.value)
  return hit ? hit.url : ''
})
const heroStyle = computed(() => (bgUrl.value ? { backgroundImage: `url("${bgUrl.value}")` } : {}))
function pickWp(id: string) {
  selectedWpId.value = id
  localStorage.setItem(WP_KEY, id)
  bgOpen.value = false
}

// ── 折叠面板 ──
const activePanels = ref<string[]>([])

// ── 时钟 ──
const clock = ref('')
let timer: ReturnType<typeof setInterval> | undefined
function tick() {
  const n = new Date()
  clock.value = [n.getHours(), n.getMinutes(), n.getSeconds()]
    .map((x) => String(x).padStart(2, '0')).join(':')
}

// ── 日期选择(周一起始) ──
const weekLabels = ['一', '二', '三', '四', '五', '六', '日']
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

// ── 节假日筛选(全部 / 法定节假日 / 节气 / 节日纪念日) ──
type FilterKind = 'all' | 'legal' | 'term' | 'festival'
const filterKind = ref<FilterKind>('all')
const filters: { key: FilterKind; name: string }[] = [
  { key: 'all', name: '全部' },
  { key: 'legal', name: '法定节假日' },
  { key: 'term', name: '二十四节气' },
  { key: 'festival', name: '节日纪念日' },
]
function kindName(k: string) { return k === 'legal' ? '法定节假日' : k === 'term' ? '节气' : '节日' }

// tyme4ts 内置公历节日仅 10 个, 补充常见纪念日/节日(m 月-d 日)
const EXTRA_FESTIVALS: Record<string, string> = {
  '1-10': '中国人民警察节', '2-14': '情人节', '5-12': '国际护士节', '7-1': '香港回归纪念日',
  '12-12': '西安事变纪念日', '12-13': '南京大屠杀死难者国家公祭日', '12-20': '澳门回归纪念日', '12-25': '圣诞节', '12-26': '毛泽东诞辰纪念日',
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
    // 小年: 腊月廿三=北小年(北方习俗), 腊月廿四=南小年(南方习俗)
    try {
      const ln = LnSolar.fromYmd(y, m, d).getLunar()
      if (ln.getMonth() === 12 && ln.getDay() === 23) out.push('北小年')
      if (ln.getMonth() === 12 && ln.getDay() === 24) out.push('南小年')
    } catch { /* ignore */ }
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

const weekName = computed(() => '星期' + ['日', '一', '二', '三', '四', '五', '六'][new Date(sel.y, sel.m - 1, sel.d).getDay()])

// ── 月历格子(周一起始) ──
interface Cell { key: string; y: number; m: number; d: number; day: number; inMonth: boolean; isToday: boolean; isSelected: boolean; weekend: boolean; subName: string; subMonth: string; term: string; festival: string; holiday: string; holidayName: string; subLabel: string; subKind: 'lunar' | 'term' | 'fest'; corner: string; cornerKind: 'today' | 'rel' | 'out'; reminders: number }
const remDatesByDay = ref<Record<string, number>>({})

const cells = computed<Cell[]>(() => {
  const first = new Date(view.y, view.m - 1, 1)
  // 周一为一周首日: getDay() 0=周日→偏移6, 1=周一→0
  const startOffset = (first.getDay() + 6) % 7
  const total = new Date(view.y, view.m, 0).getDate()
  const arr: Cell[] = []
  const prevTail = new Date(view.y, view.m - 1, 0).getDate()
  for (let i = 0; i < startOffset; i++) {
    const d = prevTail - startOffset + 1 + i
    arr.push(makeCell(view.y, view.m - 1, d, false))
  }
  for (let d = 1; d <= total; d++) arr.push(makeCell(view.y, view.m, d, true))
  while (arr.length % 7 !== 0) {
    const last = arr[arr.length - 1]
    // 逐日推进(用 Date 自动处理跨月/跨年进位), 避免 last.d+1 溢出导致日期错乱
    const next = new Date(last.y, last.m - 1, last.d + 1)
    arr.push(makeCell(next.getFullYear(), next.getMonth() + 1, next.getDate(), false))
  }
  return arr
})

// 本月节假日 / 节气一览(仅当月格子, 按日序; 随筛选变化)
const monthHolidays = computed(() => {
  const fk = filterKind.value
  const out: { key: string; m: number; d: number; label: string; kind: 'legal' | 'work' | 'fest' | 'term' }[] = []
  for (const c of cells.value) {
    if (!c.inMonth) continue
    if (c.holiday === '休' && c.holidayName && (fk === 'all' || fk === 'legal')) out.push({ key: c.key, m: c.m, d: c.d, label: c.holidayName, kind: 'legal' })
    else if (c.holiday === '班' && (fk === 'all' || fk === 'legal')) out.push({ key: c.key, m: c.m, d: c.d, label: c.holidayName ? c.holidayName + '补班' : '补班', kind: 'work' })
    else if (c.festival && (fk === 'all' || fk === 'festival')) out.push({ key: c.key, m: c.m, d: c.d, label: c.festival, kind: 'fest' })
    else if (c.term && (fk === 'all' || fk === 'term')) out.push({ key: c.key, m: c.m, d: c.d, label: c.term, kind: 'term' })
  }
  return out
})

// ── 节假日倒计时(从今天起向后扫描一年) ──
interface Ev { key: string; y: number; m: number; d: number; label: string; kind: 'legal' | 'fest' | 'term' }
function scanEvents(from: Date, days: number): Ev[] {
  const out: Ev[] = []
  for (let i = 0; i < days; i++) {
    const dt = new Date(from.getFullYear(), from.getMonth(), from.getDate() + i)
    const y = dt.getFullYear(), m = dt.getMonth() + 1, d = dt.getDate()
    let legal = '', rest = false, fest = '', term = ''
    try {
      const lh = LegalHoliday.fromYmd(y, m, d)
      if (lh) { rest = !lh.isWork(); legal = safe(() => lh.getName()) }
      const sd = SolarDay.fromYmd(y, m, d)
      const t = sd.getTerm()
      term = (t.getSolarDay().getCompareIndex() === sd.getCompareIndex()) ? safe(() => t.getName()) : ''
      fest = festivalsOf(y, m, d)[0] || ''
    } catch { /* ignore */ }
    const key = `${y}-${pad(m)}-${pad(d)}`
    if (rest && legal) out.push({ key, y, m, d, label: legal, kind: 'legal' })
    else if (fest) out.push({ key, y, m, d, label: fest, kind: 'fest' })
    else if (term) out.push({ key, y, m, d, label: term, kind: 'term' })
  }
  return out
}
const upcoming = computed<Ev[]>(() => scanEvents(new Date(), 366))
const nextEvent = computed(() => {
  const t = new Date(); t.setHours(0, 0, 0, 0)
  // 倒计时只统计法定节假日(调休放假日), 忽略节气/普通纪念日
  for (const e of upcoming.value) {
    if (e.kind !== 'legal') continue
    const ed = new Date(e.y, e.m - 1, e.d)
    if (ed >= t) return { ...e, days: Math.round((ed.getTime() - t.getTime()) / 86400000) }
  }
  return null
})
function jumpTo(e: Ev) {
  sel.y = e.y; sel.m = e.m; sel.d = e.d
  view.y = e.y; view.m = e.m
  computeLunar(); loadRecommend(); loadMonthReminders()
}

function makeCell(y: number, m: number, d: number, inMonth: boolean): Cell {
  const nd = new Date(y, m - 1, d)
  const key = `${nd.getFullYear()}-${pad(nd.getMonth() + 1)}-${pad(nd.getDate())}`
  let subName = '', subMonth = '', term = '', festival = '', holiday = '', holidayName = ''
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
    // 法定节假日 休/班 角标(调休上班日=班) + 节日名称展示
    try {
      const lh = LegalHoliday.fromYmd(nd.getFullYear(), nd.getMonth() + 1, nd.getDate())
      if (lh) { holiday = lh.isWork() ? '班' : '休'; holidayName = safe(() => lh.getName()) }
    } catch { /* ignore */ }
  } catch { /* ignore */ }
  // 第二行高亮(可空): 节气 / 节日 / 法定节假日名(按筛选); 第一行始终展示 subName(农历/星期)
  let subLabel = ''
  let subKind: 'lunar' | 'term' | 'fest' = 'lunar'
  const fk = filterKind.value
  const showLegal = fk === 'all' || fk === 'legal'
  const showTerm = fk === 'all' || fk === 'term'
  const showFest = fk === 'all' || fk === 'festival'
  if (showTerm && term) { subLabel = term; subKind = 'term' }
  if (showFest && festival) { subLabel = festival; subKind = 'fest' }
  if (showLegal && holiday === '休' && holidayName) { subLabel = holidayName; subKind = 'fest' }
  // 左上角丝带: 月内=今天/昨天/明天, 跨月补位=上月/下月
  let corner = ''
  let cornerKind: 'today' | 'rel' | 'out' = 'rel'
  const t0 = new Date(); t0.setHours(0, 0, 0, 0)
  const n0 = new Date(nd.getFullYear(), nd.getMonth(), nd.getDate())
  if (!inMonth) {
    const viewFirst = new Date(view.y, view.m - 1, 1)
    corner = n0 < viewFirst ? '上月' : '下月'
    cornerKind = 'out'
  } else {
    const diff = Math.round((n0.getTime() - t0.getTime()) / 86400000)
    if (diff === 0) { corner = '今天'; cornerKind = 'today' }
    else if (diff === -1) { corner = '昨天'; cornerKind = 'rel' }
    else if (diff === 1) { corner = '明天'; cornerKind = 'rel' }
  }
  return {
    key, y: nd.getFullYear(), m: nd.getMonth() + 1, d: nd.getDate(), day: nd.getDate(), inMonth,
    isToday: key === todayKey(), isSelected: key === selKey(),
    weekend: nd.getDay() === 0 || nd.getDay() === 6,
    subName, subMonth, term, festival, holiday, holidayName, subLabel, subKind,
    corner, cornerKind,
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
const presetColors = ['#1f6fb2', '#2d6a4f', '#e06a8b', '#6d28d9', '#f59e0b', '#ef4444']
// 表单态用纯 string(van-field 不接受 null); 提交时再转 ReminderCommand
interface RemForm { title: string; content: string; remindDate: string; remindTime: string; repeatType: ReminderRepeat; color: string }
const form = reactive<RemForm>({ title: '', content: '', remindDate: selKey(), remindTime: '', repeatType: 'NONE', color: '#1f6fb2' })

function onPickDate(d: Date) {
  form.remindDate = `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
  calShow.value = false
}
function openCreate() {
  editing.value = null
  form.title = ''; form.content = ''; form.remindDate = selKey(); form.remindTime = ''; form.repeatType = 'NONE'; form.color = '#1f6fb2'
  dialogVisible.value = true
}
function openEdit(r: CalendarReminder) {
  editing.value = r
  form.title = r.title; form.content = r.content || ''; form.remindDate = r.remindDate
  form.remindTime = r.remindTime ? r.remindTime.replace('T', ' ').slice(11, 16) : ''
  form.repeatType = r.repeatType || 'NONE'; form.color = r.color || '#1f6fb2'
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
  const savedMode = localStorage.getItem('mate_calendar_mode') as ModeKey | null
  if (savedMode) calMode.value = savedMode
  // 背景: 恢复上次选择; 无记录且存在壁纸时默认取第一张(呈现海报图), 否则素色
  const savedWp = localStorage.getItem(WP_KEY)
  if (savedWp) selectedWpId.value = savedWp
  else if ((wallpapers.value || []).length) selectedWpId.value = (wallpapers.value as CmsWallpaper[])[0].id
  computeLunar(); loadRecommend(); loadMonthReminders()
})
onBeforeUnmount(() => { if (timer) clearInterval(timer) })
watch(isLoggedIn, () => loadMonthReminders())
</script>

<style scoped>
.cal-root {
  --cal-accent: #1f6fb2;
  --cal-blue: #1f6fb2;
  --cal-ink: #143a5c;
  min-height: 100vh; color: var(--cal-ink);
  background: linear-gradient(160deg, #e9f2fb 0%, #f2f8fc 46%, #f7f3e8 100%);
  padding: 14px clamp(10px, 3vw, 28px) 40px;
  box-sizing: border-box; font-family: system-ui, -apple-system, "Segoe UI", sans-serif;
  position: relative;
}
.cal-fallback { min-height: 100vh; display: flex; align-items: center; justify-content: center; background: #eef6fb; }

.cal-topbar { position: relative; z-index: 2; display: flex; align-items: center; justify-content: flex-end; margin-bottom: 10px; }
.cal-tools { display: flex; align-items: center; gap: 8px; }
.cal-btn { border: none; cursor: pointer; border-radius: 999px; padding: 7px 13px; font-size: 13px; transition: .2s; }
.cal-btn.tiny { padding: 4px 10px; font-size: 12px; }
.cal-btn.primary { background: var(--cal-accent); color: #fff; }
.cal-btn.ghost { background: rgba(255,255,255,.72); color: var(--cal-ink); border: 1px solid rgba(31,111,178,.22); backdrop-filter: blur(4px); }
.link { color: var(--cal-accent); cursor: pointer; text-decoration: underline; }

.cal-stage { position: relative; z-index: 1; max-width: 560px; margin: 0 auto; }
.cal-col-main { min-width: 0; }
/* 桌面端: 左日历 / 右提醒双栏; 移动端堆叠为单列 */
@media (min-width: 920px) {
  .cal-stage { max-width: 1120px; display: grid; grid-template-columns: minmax(0, 1fr) 360px; gap: 20px; align-items: start; }
  .cal-panels { margin-top: 0; position: sticky; top: 14px; }
}

/* ===== 海报卡片 ===== */
.poster {
  position: relative;
  background: #fff;
  border-radius: 20px;
  overflow: hidden;
  box-shadow: 0 20px 50px rgba(20, 58, 92, .22);
}
.poster-hero {
  position: relative; height: clamp(184px, 52vw, 244px);
  background-size: cover; background-position: center; background-repeat: no-repeat;
  display: flex; align-items: flex-start; justify-content: center;
}
.poster-hero.plain { background: linear-gradient(150deg, #2a7abf 0%, #1f6fb2 55%, #6fa8d6 100%); }
.hero-veil { position: absolute; inset: 0; background: linear-gradient(180deg, rgba(20,58,92,.30) 0%, rgba(20,58,92,.04) 36%, rgba(20,58,92,.44) 100%); }
.ribbon {
  position: relative; z-index: 1; margin-top: 16px; width: 132px; padding: 12px 0 22px;
  background: linear-gradient(180deg, #2a7abf, #1f6fb2);
  color: #fff; text-align: center;
  clip-path: polygon(0 0, 100% 0, 100% 100%, 50% calc(100% - 16px), 0 100%);
  display: flex; flex-direction: column; align-items: center; line-height: 1.1;
  box-shadow: 0 8px 18px rgba(15,50,80,.35);
}
.ribbon-y { font-size: 14px; opacity: .92; letter-spacing: 1px; }
.ribbon-m { font-size: 30px; font-weight: 800; margin-top: 2px; }

.poster-nav { position: absolute; z-index: 1; left: 0; right: 0; bottom: 12px; display: flex; align-items: center; justify-content: center; gap: 12px; }
.pn-btn { width: 30px; height: 30px; border-radius: 50%; border: 1px solid rgba(255,255,255,.5); background: rgba(20,58,92,.28); color: #fff; font-size: 18px; line-height: 1; cursor: pointer; backdrop-filter: blur(4px); }
.pn-today { border: 1px solid rgba(255,255,255,.5); background: rgba(20,58,92,.28); color: #fff; border-radius: 999px; padding: 4px 14px; font-size: 13px; cursor: pointer; backdrop-filter: blur(4px); }
.poster-body { padding: 14px 16px 40px; }

.weekbar { display: grid; grid-template-columns: repeat(7, 1fr); text-align: center; font-size: 14px; font-weight: 600; color: var(--cal-blue); margin: 2px 0 8px; }
.weekbar .wk { color: #e06a8b; }

.grid { display: grid; grid-template-columns: repeat(7, 1fr); gap: 4px; }
.cell { position: relative; min-height: 68px; border-radius: 12px; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 1px; cursor: pointer; transition: .12s; overflow: hidden; }
.cell:hover { background: rgba(31,111,178,.06); }
.cell.mute { opacity: .3; }
.c-day { font-size: 20px; font-weight: 800; color: var(--cal-ink); width: 34px; height: 34px; display: flex; align-items: center; justify-content: center; border-radius: 50%; }
.cell.weekend .c-day { color: var(--cal-blue); }
.c-lunar { font-size: 10px; line-height: 1.15; color: #6b7c8c; max-width: 100%; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; padding: 0 4px; }
.c-sub { font-size: 10px; line-height: 1.15; max-width: 100%; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; padding: 0 4px; }
.c-sub.k-lunar { color: #6b7c8c; }
.c-sub.k-term { color: #2d6a4f; font-weight: 600; }
.c-sub.k-fest { color: #e06a8b; font-weight: 600; }
.cell.rest .c-day { background: var(--cal-blue); color: #fff; }
.cell.sel { background: rgba(31,111,178,.12); box-shadow: inset 0 0 0 1.5px var(--cal-blue); }
.cell.today { background: rgba(245,158,11,.10); }
.cell.today .c-day { color: var(--cal-blue); }
.corner { position: absolute; top: 0; left: 0; font-style: normal; font-size: 9px; font-weight: 700; line-height: 1; color: #fff; padding: 3px 7px 4px 4px; border-radius: 0 0 10px 0; z-index: 2; }
.corner-today { background: #f59e0b; }
.corner-rel { background: #94a3b8; }
.corner-out { background: #cbd5e1; color: #64748b; }
.hb { position: absolute; top: 3px; right: 5px; font-style: normal; font-size: 10px; font-weight: 700; width: 15px; height: 15px; border-radius: 4px; display: flex; align-items: center; justify-content: center; }
.hb-rest { color: #e06a8b; }
.hb-work { color: #8a97a3; }
.c-rem { position: absolute; bottom: 4px; right: 6px; font-style: normal; font-size: 9px; color: var(--cal-accent); }

/* 本月节假日 / 节气一览 */
.holiday-strip { margin-top: 14px; padding-top: 12px; border-top: 1px dashed rgba(31,111,178,.2); }
.hs-label { display: block; font-size: 12px; color: #8a97a3; margin-bottom: 6px; }
.hs-chips { display: flex; flex-wrap: wrap; gap: 6px; }
.hs-chip { font-size: 12px; padding: 3px 9px; border-radius: 999px; background: rgba(224,106,139,.1); color: #e06a8b; border: 1px solid rgba(224,106,139,.22); }
.hs-chip b { font-weight: 700; margin-right: 4px; font-variant-numeric: tabular-nums; }
.hs-chip.k-term { background: rgba(45,106,79,.1); color: #2d6a4f; border-color: rgba(45,106,79,.22); }
.hs-chip.k-legal { background: rgba(31,111,178,.1); color: var(--cal-blue); border-color: rgba(31,111,178,.22); }
.hs-chip.k-work { background: rgba(138,151,163,.16); color: #6b7c8c; border-color: rgba(138,151,163,.3); }

/* 节假日倒计时(置底低调提示) */
.countdown { display: flex; align-items: center; gap: 6px; margin-top: 12px; padding: 8px 12px; border-radius: 10px; cursor: pointer; background: rgba(20,58,92,.04); font-size: 13px; color: #8a97a3; }
.countdown .cd-ico { font-size: 13px; opacity: .75; }
.countdown .cd-text b { font-weight: 600; color: var(--cal-ink); }

/* 节假日筛选 */
.cal-filters { display: flex; flex-wrap: wrap; gap: 6px; margin-top: 14px; }
.cf-btn { border: 1px solid rgba(31,111,178,.18); background: rgba(31,111,178,.06); color: var(--cal-ink); border-radius: 999px; padding: 4px 12px; font-size: 12px; cursor: pointer; transition: .15s; }
.cf-btn:hover { border-color: var(--cal-blue); }
.cf-btn.on { background: var(--cal-blue); border-color: var(--cal-blue); color: #fff; }

.cal-legend { display: flex; flex-wrap: wrap; gap: 12px; margin-top: 12px; font-size: 11px; color: #6b7c8c; }
.cal-legend span { display: inline-flex; align-items: center; gap: 4px; }
.lg-dot { width: 12px; height: 12px; border-radius: 50%; display: inline-block; }
.lg-dot.rest { background: var(--cal-blue); }
.lg-dot.work { background: #c9d4de; box-shadow: inset 0 0 0 1.5px #8a97a3; }
.lg-txt { font-weight: 700; font-style: normal; }
.lg-txt.fest { color: #e06a8b; } .lg-txt.term { color: #2d6a4f; }

/* ===== 功能折叠区 ===== */
.cal-panels { margin-top: 16px; min-width: 0; }
.cal-panels :deep(.van-hairline--top-bottom::after),
.cal-panels :deep(.van-collapse-item--border::after) { display: none; }
.cal-panels :deep(.van-collapse-item) { background: rgba(255,255,255,.82); border-radius: 12px; margin-bottom: 10px; overflow: hidden; backdrop-filter: blur(6px); }
.cal-panels :deep(.van-cell) { background: transparent; }

.cal-detail { position: relative; background: rgba(255,255,255,.86); border-radius: 16px; padding: 14px 16px 16px; margin-bottom: 14px; backdrop-filter: blur(6px); box-shadow: 0 8px 24px rgba(20,58,92,.10); }
.cd-head { font-size: 13px; font-weight: 700; color: var(--cal-blue); letter-spacing: 1px; margin-bottom: 10px; }
.det-clock { font-size: 40px; font-weight: 800; letter-spacing: 3px; color: var(--cal-blue); font-variant-numeric: tabular-nums; }
.det-goday { font-size: 16px; margin-top: 4px; color: var(--cal-ink); }
.det-lunar { font-size: 15px; margin-top: 2px; color: #47607a; }
.det-badges { display: flex; flex-wrap: wrap; gap: 6px; margin: 12px 0; }
.badge { background: rgba(31,111,178,.08); border: 1px solid rgba(31,111,178,.16); color: var(--cal-ink); padding: 3px 10px; border-radius: 999px; font-size: 12px; }
.badge.term { color: #2d6a4f; } .badge.fest { color: #b07d18; } .badge.holiday { color: #e06a8b; }
.det-modes { display: flex; flex-wrap: wrap; gap: 6px; }
.mode-btn { background: rgba(31,111,178,.06); border: 1px solid rgba(31,111,178,.18); color: var(--cal-ink); padding: 4px 12px; border-radius: 999px; font-size: 12px; cursor: pointer; transition: .15s; }
.mode-btn:hover { border-color: var(--cal-blue); }
.mode-btn.on { background: var(--cal-blue); border-color: var(--cal-blue); color: #fff; }

.rec-block { padding: 4px 0 8px; }
.rec-h { margin-bottom: 4px; }
.rec { padding: 8px 0; border-top: 1px dashed rgba(31,111,178,.18); }
.rec:first-of-type { border-top: none; }
.rec-title { font-size: 15px; font-weight: 600; display: flex; align-items: center; gap: 8px; }
.rec-title a { color: var(--cal-ink); text-decoration: none; }
.rec-title a:hover { color: var(--cal-accent); }
.score { color: #f59e0b; font-size: 13px; font-weight: 700; }
.rec-sub { font-size: 12px; color: #6b7c8c; margin: 3px 0; }
.rec-copy { font-size: 13px; color: #47607a; line-height: 1.5; }
.rec-anniv { font-size: 12px; color: #2d6a4f; margin-top: 3px; }
.card-mode { font-size: 12px; color: #8a97a3; margin-top: 6px; text-align: right; }
.card-loading, .card-empty, .card-login-tip { font-size: 13px; color: #6b7c8c; padding: 6px 0; }
.tag { font-size: 12px; padding: 2px 8px; border-radius: 6px; color: #fff; }
.tag.movie { background: #e06a8b; } .tag.book { background: #0077b6; }

.rem-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 6px; }
.rem-day { font-size: 13px; color: #6b7c8c; font-variant-numeric: tabular-nums; }
.rem-list { list-style: none; margin: 0; padding: 0; }
.rem-item { display: flex; align-items: flex-start; gap: 8px; padding: 8px 0; border-top: 1px dashed rgba(31,111,178,.18); }
.rem-item:first-child { border-top: none; }
.rem-item.done { opacity: .5; }
.rem-item.done .rem-title { text-decoration: line-through; }
.rem-check input { width: 16px; height: 16px; margin-top: 2px; cursor: pointer; }
.rem-body { flex: 1; }
.rem-title { font-size: 14px; color: var(--cal-ink); display: flex; align-items: center; gap: 6px; flex-wrap: wrap; }
.rem-color { width: 8px; height: 8px; border-radius: 50%; display: inline-block; }
.rem-time { font-size: 12px; color: var(--cal-accent); }
.rem-repeat { font-size: 11px; background: rgba(31,111,178,.08); border-radius: 4px; padding: 1px 5px; }
.rem-content { font-size: 12px; color: #6b7c8c; margin-top: 2px; }
.rem-ops { display: flex; gap: 6px; }
.op { background: none; border: none; color: #47607a; opacity: .8; cursor: pointer; font-size: 12px; }
.op:hover { opacity: 1; } .op.danger { color: #e06a8b; }

/* ===== 背景选择弹层 ===== */
.bg-sheet { padding: 16px 16px 24px; }
.bg-sheet-h { font-size: 16px; font-weight: 700; color: var(--cal-ink); margin-bottom: 12px; }
.bg-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px; }
.bg-item { position: relative; border: 2px solid transparent; border-radius: 12px; overflow: hidden; cursor: pointer; padding: 0; background: #f0f3f6; }
.bg-item.on { border-color: var(--cal-blue); }
.bg-item img { width: 100%; height: 108px; object-fit: cover; display: block; }
.bg-plain-thumb { width: 100%; height: 108px; display: block; background: linear-gradient(160deg, #dcefff, #f7f3e8); }
.bg-name { display: block; font-size: 12px; color: var(--cal-ink); padding: 5px 4px; background: rgba(255,255,255,.9); }

/* 提醒弹窗表单 */
.rem-form { padding: 8px 4px 16px; }
.rep-opts { display: flex; flex-wrap: wrap; gap: 6px; }
.rep-btn { border: 1px solid #dcdee0; background: #fff; color: #646566; border-radius: 999px; padding: 3px 10px; font-size: 12px; cursor: pointer; }
.rep-btn.on { background: var(--cal-blue); border-color: var(--cal-blue); color: #fff; }
.color-opts { display: flex; gap: 8px; }
.color-dot { width: 22px; height: 22px; border-radius: 50%; border: 2px solid transparent; cursor: pointer; }
.color-dot.on { border-color: #323233; transform: scale(1.15); }
</style>
