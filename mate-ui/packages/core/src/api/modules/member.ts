import { client } from '../client'
import { memberHeaders } from '../memberSession'
import type { Result, PageResult } from '../../types/result'
import type {
  Member, MemberLevel, MemberLevelCommand, MemberQuery,
  SignInRecord, PointsLog, SignInResult, PointsResult, GrowthResult, MemberLoginLog,
  MemberAuthResult, MemberLoginCommand, MemberRegisterCommand, MemberProfileCommand,
} from '../../types/member'

// Re-export the domain types so views can import everything from one module.
export type {
  Member, MemberLevel, MemberLevelCommand, MemberQuery,
  SignInRecord, PointsLog, SignInResult, PointsResult, GrowthResult, MemberLoginLog,
  MemberStatus, PointsChangeType,
  MemberAuthResult, MemberLoginCommand, MemberRegisterCommand, MemberProfileCommand,
} from '../../types/member'

type Q = Record<string, any>

// ── C 端注册/登录 /member/auth (免登录) ────────────────────────────────────────
export const memberAuthApi = {
  register: (data: MemberRegisterCommand) =>
    client.post<any, Result<MemberAuthResult>>('/member/auth/register', data),
  /** 帐号名或手机号 + 密码; 兼容历史 MD5, 首登自动升级 BCrypt。 */
  login: (data: MemberLoginCommand) =>
    client.post<any, Result<MemberAuthResult>>('/member/auth/login', data),
  /** 短信验证码(dev mock, 固定码 123456 仅后端日志打印)。 */
  sendSms: (mobile: string) =>
    client.post<any, Result<void>>('/member/auth/sms', { mobile }),
  logout: () => client.post<any, Result<void>>('/member/auth/logout', null, memberHeaders()),
}

// ── 后台会员管理 /member/admin ─────────────────────────────────────────────────
export const memberAdminApi = {
  pageMembers: (params?: Q) => client.get<any, Result<PageResult<Member>>>('/member/admin/members', { params }),
  getMember: (id: string) => client.get<any, Result<Member>>(`/member/admin/members/${id}`),
  freeze: (id: string) => client.put<any, Result<void>>(`/member/admin/members/${id}/freeze`),
  unfreeze: (id: string) => client.put<any, Result<void>>(`/member/admin/members/${id}/unfreeze`),
  /** 设置/解除“下次登录强制改密”(沉睡导入账号加固)。 */
  setRequirePwdChange: (id: string, required = true) =>
    client.put<any, Result<void>>(`/member/admin/members/${id}/require-pwd-change`, null, { params: { required } }),
  /** 后台手动设置 VIP 到期时间(yyyy-MM-ddTHH:mm:ss); 不传/空串 = 清除 VIP。 */
  setVipExpire: (id: string, expireAt?: string) =>
    client.put<any, Result<void>>(`/member/admin/members/${id}/vip`, null, { params: { expireAt } }),
  adjustPoints: (id: string, delta: number, remark?: string) =>
    client.post<any, Result<PointsResult>>(`/member/admin/members/${id}/points`, null, { params: { delta, remark } }),
  adjustGrowth: (id: string, delta: number, remark?: string) =>
    client.post<any, Result<GrowthResult>>(`/member/admin/members/${id}/growth`, null, { params: { delta, remark } }),

  // 等级
  listLevels: () => client.get<any, Result<MemberLevel[]>>('/member/admin/levels'),
  createLevel: (data: MemberLevelCommand) => client.post<any, Result<string>>('/member/admin/levels', data),
  updateLevel: (id: string, data: MemberLevelCommand) => client.put<any, Result<void>>(`/member/admin/levels/${id}`, data),
  deleteLevel: (id: string) => client.delete<any, Result<void>>(`/member/admin/levels/${id}`),

  // 签到记录 / 积分流水
  pageSignInRecords: (params?: Q) => client.get<any, Result<PageResult<SignInRecord>>>('/member/admin/sign-ins', { params }),
  pagePointsLogs: (params?: Q) => client.get<any, Result<PageResult<PointsLog>>>('/member/admin/points-logs', { params }),

  // 会员登录日志
  pageLoginLogs: (params?: Q) => client.get<any, Result<PageResult<MemberLoginLog>>>('/member/admin/login-logs', { params }),

  // 在线会员(C 端会员会话) —— 查看 / 强制下线
  onlineMembers: (params?: Q) => client.get<any, Result<PageResult<any>>>('/member/admin/online', { params }),
  kickOnlineMember: (memberId: string) => client.post<any, Result<void>>(`/member/admin/online/${memberId}/kick`),
}

// ── C 端自助 /member (优先 member token; 单体联调兼容 admin 会话 + memberId 参数) ──
export const memberSelfApi = {
  info: (memberId?: string) => client.get<any, Result<Member>>('/member/info', { params: { memberId }, ...memberHeaders() }),
  updateProfile: (data: MemberProfileCommand, memberId?: string) =>
    client.put<any, Result<Member>>('/member/profile', data, { params: { memberId }, ...memberHeaders() }),
  changePassword: (oldPassword: string, newPassword: string, memberId?: string) =>
    client.put<any, Result<void>>('/member/password', { oldPassword, newPassword }, { params: { memberId }, ...memberHeaders() }),
  signIn: (memberId?: string) => client.post<any, Result<SignInResult>>('/member/sign-in', null, { params: { memberId }, ...memberHeaders() }),
}

/** Aggregated member API namespace. */
export const memberApi = {
  auth: memberAuthApi,
  admin: memberAdminApi,
  self: memberSelfApi,
}
