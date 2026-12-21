/** lunar-javascript 为纯 JS 库(6tail), 此处仅声明挂历页用到的最小 API。 */
declare module 'lunar-javascript' {
  export const Solar: {
    fromYmd(y: number, m: number, d: number): LunarSolar
  }
  export const Foto: {
    fromLunar(lunar: Lunar): LunarFoto
  }
  export const Tao: {
    fromLunar(lunar: Lunar): LunarTao
  }
  export interface LunarSolar {
    getLunar(): Lunar
  }
  export interface Lunar {
    getFoto(): LunarFoto
    getTao(): LunarTao
    getDay(): number
    getMonth(): number
    getDayInChinese(): string
    getMonthInChinese(): string
    toString(): string
  }
  export interface LunarFoto {
    toString(): string
    toFullString(): string
    getFestivals(): string[]
    getOtherFestivals(): string[]
  }
  export interface LunarTao {
    toString(): string
    toFullString(): string
    getFestivals(): string[]
  }
}
