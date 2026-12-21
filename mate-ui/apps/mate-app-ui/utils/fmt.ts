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

/** LocalDateTime 字符串 → 'MM-DD HH:mm' / 'YYYY-MM-DD' */
export function fmtDate(v?: string, withTime = true): string {
  if (!v) return '-'
  const s = v.replace('T', ' ')
  return withTime ? s.slice(5, 16) : s.slice(0, 10)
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
