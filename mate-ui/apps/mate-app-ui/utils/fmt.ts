// 公共小工具(自动导入: utils/ 目录)

/** 权益 JSON 字符串 → 数组(解析失败返回空) */
export function parseBenefits(json?: string): string[] {
  if (!json) return []
  try {
    const arr = JSON.parse(json)
    return Array.isArray(arr) ? arr.map(String) : []
  } catch {
    return []
  }
}

/** 轮播图 JSON 字符串 → URL 数组(兼容单封面回退) */
export function parseImages(images?: string, coverUrl?: string): string[] {
  const arr = parseBenefits(images).filter((u) => u.startsWith('http') || u.startsWith('/'))
  if (arr.length) return arr
  return coverUrl ? [coverUrl] : []
}

/** 券适用人群角标文案(0/空=同享不展示) */
export function userScopeText(userScope?: number): string {
  return userScope === 1 ? '新人专享' : userScope === 2 ? '老友专享' : ''
}

/** LocalDateTime 字符串 → 'MM-DD HH:mm' / 'YYYY-MM-DD' */
export function fmtDate(v?: string, withTime = true): string {
  if (!v) return '-'
  const s = v.replace('T', ' ')
  return withTime ? s.slice(5, 16) : s.slice(0, 10)
}

/** 手机号脱敏: 13832516248 → 138****6248 */
export function maskMobile(v?: string | null): string {
  if (!v) return '-'
  const s = String(v).trim()
  return s.length >= 7 ? `${s.slice(0, 3)}****${s.slice(-4)}` : s
}

/** 账号脱敏: 保留前3后2, 中间打码(q_13832516248 → q_1****48) */
export function maskAccount(v?: string | null): string {
  if (!v) return '-'
  const s = String(v).trim()
  if (s.length <= 3) return `${s[0]}**`
  return `${s.slice(0, 3)}****${s.slice(-2)}`
}

/** 券面额文案: 满减 "¥20" / 折扣 "8.5折" */
export function couponAmountText(couponType?: number, discount?: number): string {
  return couponType === 2 ? `${discount}折` : `¥${discount}`
}

/** 剩余支付秒数(<=0 表示已超时) */
export function payRemainSeconds(expireAt?: string): number {
  if (!expireAt) return 0
  return Math.floor((new Date(expireAt).getTime() - Date.now()) / 1000)
}
