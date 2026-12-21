// 会员会话(cookie 版): 与后台 admin 会话完全隔离。
// 存 cookie 而非 localStorage —— Nuxt SSR 端也能读到, 服务端渲染携带登录态。
import { computed } from 'vue'

export interface MemberSessionState {
  tokenValue: string
  tokenName: string
  memberId: string
  name: string
}

const OPTS = { maxAge: 60 * 60 * 24 * 30, sameSite: 'lax' as const, path: '/' }

export function useMemberSession() {
  const token = useCookie<string | null>('mate_member_token', OPTS)
  const tokenName = useCookie<string | null>('mate_member_token_name', OPTS)
  const memberId = useCookie<string | null>('mate_member_id', OPTS)
  const name = useCookie<string | null>('mate_member_name', OPTS)

  const isLoggedIn = computed(() => !!token.value)

  /** 登录/注册成功后落盘(响应体: {tokenName, tokenValue, member})。 */
  function save(result: { tokenName?: string; tokenValue?: string; member?: { id?: string; nickname?: string; username?: string; mobile?: string } }) {
    token.value = result.tokenValue || null
    tokenName.value = result.tokenName || 'Authorization'
    const m = result.member || {}
    memberId.value = m.id || null
    name.value = m.nickname || m.username || (m.mobile ? String(m.mobile).slice(-4) : '会员')
  }

  function clear() {
    token.value = null
    tokenName.value = null
    memberId.value = null
    name.value = null
  }

  /** 鉴权头: 未登录返回空对象(公开接口匿名可用)。 */
  function authHeader(): Record<string, string> {
    if (!token.value) return {}
    const h = tokenName.value || 'Authorization'
    return { [h]: token.value.startsWith('Bearer ') ? token.value : `Bearer ${token.value}` }
  }

  return { token, tokenName, memberId, name, isLoggedIn, save, clear, authHeader }
}

/** 需要登录的操作统一入口: 未登录跳登录页并带 redirect。 */
export function requireLogin(redirect?: string): boolean {
  const { isLoggedIn } = useMemberSession()
  if (isLoggedIn.value) return true
  navigateTo('/login?redirect=' + encodeURIComponent(redirect || useRoute().fullPath))
  return false
}
