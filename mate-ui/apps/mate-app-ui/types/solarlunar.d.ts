// solarlunar 2.0.7 无官方类型声明, 按其真实 API(solar2lunar)最小补链。
declare module 'solarlunar' {
  interface LunarResult {
    lYear: number
    lMonth: number
    lDay: number
    animal: string
    /** 农历月中文, 如 "十月" */
    monthCn: string
    /** 农历日中文, 如 "初八" */
    dayCn: string
    /** 干支年, 如 "乙未" */
    gzYear: string
    gzMonth: string
    gzDay: string
    /** 公历星期(数字), 0=周日 */
    nWeek: number
    /** 公历星期中文, 如 "星期四" */
    ncWeek: string
    isLeap: boolean
    isToday: boolean
    term?: string
  }
  const solarLunar: {
    solar2lunar: (year: number, month: number, day: number) => LunarResult
    lunar2solar: (year: number, month: number, day: number, isLeapMonth?: boolean) => Record<string, unknown>
  }
  export default solarLunar
}
