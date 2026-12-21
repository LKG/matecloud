// 会员体系类型定义 (mate-member, 电商会员底座)
// 字段与后端 vip.mate.member 各上下文视图保持一致。

/** 会员状态: 1正常/2冻结/3注销 */
export type MemberStatus = 1 | 2 | 3

/** 积分/成长值变动类型(6=积分兑换补签卡) */
export type PointsChangeType = 1 | 2 | 3 | 4 | 5 | 6

/** 会员(C 端账号) */
export interface Member {
  id: string
  memberNo: string
  username?: string
  mobile: string
  nickname?: string
  avatar?: string
  gender?: number
  birthday?: string
  status: MemberStatus
  levelId?: string
  levelName?: string
  points: number
  growth: number
  registerSource?: string
  /** 邮箱(登录辅助键, 可空) */
  email?: string
  /** 1=要求下次登录强制改密(沉睡导入账号加固) */
  requirePwdChange?: number
  /** 推荐人 */
  referee?: string
  /** QQ 号 */
  qq?: string
  /** 注册渠道: QUICK/WECHAT_MP/BAIDU/QQ/ADMIN_IMPORT */
  channel?: string
  /** 真实姓名 */
  realName?: string
  /** 是否 VIP */
  isVip?: number
  /** VIP 到期时间(商城套餐支付/后台手动开通后写入) */
  vipExpireAt?: string
  lastLoginAt?: string
  lastSignInDate?: string
  continuousSignDays: number
  totalSignDays: number
  /** 补签卡持有数(购买/兑换增加, 补签消耗) */
  makeupCards?: number
  remark?: string
  createdAt?: string
  updatedAt?: string
}

/** 会员等级配置 */
export interface MemberLevel {
  id: string
  name: string
  levelNo: number
  growthThreshold: number
  discountRate: number
  pointsEarnRate: number
  privileges?: string
  isDefault: number
}

/** 等级新增/编辑命令 */
export interface MemberLevelCommand {
  name: string
  levelNo: number
  growthThreshold: number
  discountRate?: number
  pointsEarnRate?: number
  privileges?: string
  isDefault?: number
}

/** 签到记录 */
export interface SignInRecord {
  id: string
  memberId: string
  memberName?: string
  signDate: string
  points: number
  continuousDays: number
  rewardBonus: number
  createdAt?: string
}

/** 积分流水 */
export interface PointsLog {
  id: string
  memberId: string
  memberName?: string
  changeType: PointsChangeType
  changePoints: number
  balanceAfter: number
  sourceId?: string
  remark?: string
  operatorId?: string
  createdAt?: string
}

/** 签到结果明细 */
export interface SignInResult {
  signDate: string
  continuousDays: number
  totalSignDays: number
  basePoints: number
  rewardBonus: number
  pointsGain: number
  pointsBalance: number
  growthBalance: number
  upgraded: boolean
  levelName?: string
}

/** 积分调整结果 */
export interface PointsResult {
  change: number
  balanceAfter: number
}

/** 成长值调整结果 */
export interface GrowthResult {
  change: number
  growthAfter: number
  upgraded: boolean
  levelName?: string
}

/** 注册/登录成功返回: 会员独立 token + 会员信息 + 是否需强制改密 */
export interface MemberAuthResult {
  tokenName: string
  tokenValue: string
  expiresIn: number
  member: Member
  pwdChangeRequired: boolean
}

/** C 端注册命令(快捷/完整/渠道绑定) */
export interface MemberRegisterCommand {
  mobile: string
  password: string
  username?: string
  nickname?: string
  registerSource?: string
  email?: string
  referee?: string
  qq?: string
  channel?: string
  /** MANUAL=手动注册(校验帐号名), 其余走前缀自动生成 */
  registerType?: 'MANUAL' | 'QUICK' | 'WECHAT_MP' | 'BAIDU' | 'QQ'
  captchaVerification?: string
  smsCode?: string
}

/** C 端登录命令(注册号/手机号/邮箱智能推测 + 密码, account 优先) */
export interface MemberLoginCommand {
  /** 含 @ 按邮箱、纯数字按手机号、其余按注册号 */
  account?: string
  mobile?: string
  password: string
  remember?: boolean
}

/** 个人中心资料更新命令(null 字段不改动) */
export interface MemberProfileCommand {
  nickname?: string
  avatar?: string
  gender?: number
  birthday?: string
  email?: string
  qq?: string
}

/** 会员分页查询条件 */
export interface MemberQuery {
  keyword?: string
  status?: MemberStatus
  levelId?: string
  beginDate?: string
  endDate?: string
  pageNum?: number
  pageSize?: number
}

/** 会员登录日志(mate_member_login_log) */
export interface MemberLoginLog {
  id: string
  memberId?: string
  memberNo?: string
  mobile?: string
  nickname?: string
  loginType?: 'PASSWORD' | 'REGISTER' | 'MOBILE'
  clientIp?: string
  userAgent?: string
  status?: 0 | 1
  failMsg?: string
  createdAt?: string
}
