// C 端会员会话工具 —— localStorage 键与后台 admin (mate_token) 彻底隔离。
// 公共挂历页 / 会员登录 / 注册 / 个人中心共用; header() 返回显式鉴权头,
// client.ts 拦截器会尊重它而不用后台 mate_token 覆盖。

export const MEMBER_TOKEN_KEY = 'mate_member_token'
export const MEMBER_TOKEN_NAME_KEY = 'mate_member_token_name'
export const MEMBER_NAME_KEY = 'mate_member_name'
export const MEMBER_ID_KEY = 'mate_member_id'

function ls(): Storage | undefined {
  return typeof localStorage !== 'undefined' ? localStorage : undefined
}

export interface MemberSessionMember {
  id?: string
  nickname?: string
  username?: string
  mobile?: string
}

/** 登录/注册成功后落盘会员会话(token + tokenName + 展示名 + id)。 */
export function saveMemberSession(result: {
  tokenName?: string
  tokenValue?: string
  member?: MemberSessionMember
}): boolean {
  const store = ls()
  if (!store || !result?.tokenValue) return false
  store.setItem(MEMBER_TOKEN_KEY, result.tokenValue)
  store.setItem(MEMBER_TOKEN_NAME_KEY, result.tokenName || 'Authorization')
  const m = result.member || {}
  const name = m.nickname || m.username || (m.mobile ? String(m.mobile).slice(-4) : '会员')
  store.setItem(MEMBER_NAME_KEY, name)
  if (m.id) store.setItem(MEMBER_ID_KEY, m.id)
  return true
}

/** 清除会员会话(登出 / 401)。 */
export function clearMemberSession(): void {
  const store = ls()
  if (!store) return
  store.removeItem(MEMBER_TOKEN_KEY)
  store.removeItem(MEMBER_TOKEN_NAME_KEY)
  store.removeItem(MEMBER_NAME_KEY)
  store.removeItem(MEMBER_ID_KEY)
}

export function isMemberLoggedIn(): boolean {
  return !!ls()?.getItem(MEMBER_TOKEN_KEY)
}

export function getMemberName(): string {
  return ls()?.getItem(MEMBER_NAME_KEY) || '会员'
}

export function getMemberId(): string | null {
  return ls()?.getItem(MEMBER_ID_KEY) ?? null
}

/**
 * 会员鉴头: 已登录返回 { headers: { <tokenName>: Bearer <token> } },
 * 未登录返回空对象(请求回落 admin 会话或匿名, 由后端决定)。
 */
export function memberHeaders(): { headers: Record<string, string> } {
  const store = ls()
  const t = store?.getItem(MEMBER_TOKEN_KEY)
  if (!t) return { headers: {} }
  const name = store?.getItem(MEMBER_TOKEN_NAME_KEY) || 'Authorization'
  return { headers: { [name]: t.startsWith('Bearer ') ? t : `Bearer ${t}` } }
}
