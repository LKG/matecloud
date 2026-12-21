// Types — aligned with Java mate-api + mate-auth
export type {
  Result,
  PageQuery,
  PageResult,
} from './types/result'
export type {
  UserInfo,
  PasswordLoginCommand,
  SmsLoginCommand,
  SmsSendCommand,
  RegisterCommand,
  LoginResult,
  CaptchaChallenge,
  CaptchaVerifyResult,
} from './types/user'
export { UserStatus } from './types/user'

// API client
export { client } from './api/client'
export { BizError } from './error/BizError'

// URL registry (platform-agnostic; usable from mobile / desktop / admin)
export { Endpoints } from './api/endpoints'
export type { EndpointKey } from './api/endpoints'

// API modules
export { authApi } from './api/modules/auth'
export { userApi } from './api/modules/user'
export { adminApi } from './api/modules/admin'
export type { MenuItem, MenuType, Role, AdminInfo, DictData, Dept } from './api/modules/admin'
export type {
  DictType,
  DictDataItem,
  CreateDictTypeCommand,
  UpdateDictTypeCommand,
  CreateDictDataCommand,
  UpdateDictDataCommand,
  OperationLogDetail,
  LoginLogDetail,
} from './types/admin'
export { configApi } from './api/modules/config'
export type { ConfigItem, ConfigQuery } from './api/modules/config'
export { gatewayApi } from './api/modules/gateway'
export type {
  RouteMode,
  RateLimitKeyType,
  GrayRule,
  RateLimitRule,
  TimeoutRule,
  VersionStat,
  InstanceView,
  ServiceView,
  RouteTestResult,
  TimeoutView,
} from './api/modules/gateway'
export { channelApi } from './api/modules/channel'
export type {
  ChannelView,
  ChannelProviderView,
  ChannelFieldSpec,
  ChannelFieldType,
  ChannelTestResult,
} from './api/modules/channel'
export { ssoApi } from './api/modules/sso'
export type { SsoSyncResult, SsoSyncMode } from './api/modules/sso'
export { modelApi } from './api/modules/model'
export type {
  ModelFieldType,
  ModelFieldSpec,
  ModelProviderView,
  ModelDescriptorView,
  SystemModelView,
  ModelGatewayView,
  ModelTestResult,
  ModelProviderRequest,
  ModelGatewayRequest,
} from './api/modules/model'
export { materialApi } from './api/modules/material'
export type {
  MaterialType,
  MaterialItem,
  MaterialCategory,
  MaterialCategoryList,
  MaterialQuery,
} from './api/modules/material'
export { logApi } from './api/modules/log'
export type {
  OperationLogItem,
  LoginLogItem,
  OperationLogQuery,
  LoginLogQuery,
} from './api/modules/log'
export { dashboardApi } from './api/modules/dashboard'
export type { DashboardVO, DailyStat, ServiceStatus } from './api/modules/dashboard'
export { monitorApi } from './api/modules/monitor'
export type { ServerInfoVO, CacheInfoVO, CacheKeyItem, CacheKeyDetail } from './api/modules/monitor'
export { tenantApi, TenantStatus } from './api/modules/tenant'
export { noticeApi } from './api/modules/notice'
export type { NoticeRecord, NoticeQuery, SendNoticeCommand, NoticeChannel, NoticeBusinessType } from './api/modules/notice'
export type { TenantInfo, TenantPackageInfo, TenantCommand } from './api/modules/tenant'
export { aiApi } from './api/modules/ai'
export type {
  ConversationView, MessageView, ConversationDetail, ConversationCreate,
  AgentView, McpServerView, ProviderView, ProviderRequest,
} from './api/modules/ai'

// CRM (mate-crm, RFC-065)
export {
  crmApi, leadApi, customerApi, contactApi, followUpApi, poolConfigApi,
  businessApi, productApi, contractApi, repaymentApi, invoiceApi,
  afterSaleApi, approvalApi, taskApi, statsApi, crmAiApi, queryApi,
} from './api/modules/crm'
export type {
  Lead, LeadCommand, LeadStatus,
  Customer, CustomerCommand, CustomerStatus,
  Contact, ContactCommand,
  FollowUp, FollowUpCommand, FollowBizType,
  PoolConfig, PoolConfigCommand,
  Business, BusinessCommand, BusinessDetail, BusinessStage, BusinessProductLine,
  Product, ProductCommand,
  Contract, ContractCommand, ContractDetail, ContractStatus, ContractProductLine,
  PaymentPlan, PaymentPlanCommand, Repayment, RepaymentCommand,
  Invoice, InvoiceCommand,
  AfterSale, AfterSaleCommand, AfterSaleDetail, AfterSaleLog, AfterSaleType, AfterSaleStatus,
  Approval, ApprovalDetail, ApprovalStatus, ApprovalNode, ApprovalRecord,
  CrmTask, TaskCommand, TaskStatus,
  CrmDashboard, FunnelStage, MemberStat, MonthTrend,
  CustomerInsight,
  AdvancedQuery, ConditionGroup, QueryCondition, QueryFieldMeta, QueryFieldOption,
  QueryFieldType, FilterOperator, SavedFilterVO, SavedFilterRequest,
} from './types/crm'

// Member (mate-member, 电商会员体系)
export {
  memberApi, memberAuthApi, memberAdminApi, memberSelfApi,
} from './api/modules/member'
export type {
  Member, MemberLevel, MemberLevelCommand, MemberQuery,
  SignInRecord, PointsLog, SignInResult, PointsResult, GrowthResult, MemberLoginLog,
  MemberStatus, PointsChangeType,
  MemberAuthResult, MemberLoginCommand, MemberRegisterCommand, MemberProfileCommand,
} from './types/member'
// 会员会话工具(C 端 token 与后台 admin 隔离)
export {
  saveMemberSession, clearMemberSession, isMemberLoggedIn,
  getMemberName, getMemberId, memberHeaders,
  MEMBER_TOKEN_KEY, MEMBER_TOKEN_NAME_KEY, MEMBER_NAME_KEY, MEMBER_ID_KEY,
} from './api/memberSession'

// Shop (mate-shop, 商城: 商品/购物车/优惠券/订单)
export {
  shopApi, shopProductApi, shopCartApi, shopCouponApi, shopOrderApi, shopAdminApi,
} from './api/modules/shop'
export type {
  ShopProduct, ShopProductCommand, ShopProductType,
  ShopCouponTemplate, ShopCouponCommand, ShopCouponCenterItem, ShopMemberCoupon, ShopCouponStatus,
  ShopCartItem, ShopOrder, ShopOrderItem, ShopOrderCreateCommand, ShopOrderItemCommand,
  ShopOrderResult, ShopCheckoutCoupon, ShopOrderStatus, ShopSaleStatus,
} from './types/shop'

// CMS (mate-system cms 上下文: 首页壁纸 + 首页导航宫格)
export {
  cmsApi, cmsPublicApi, cmsAdminApi,
} from './api/modules/cms'
export type {
  CmsWallpaper, CmsNav, CmsWallpaperCommand, CmsNavCommand,
} from './types/cms'

// Calendar (公共挂历页: 电影/图书推荐 + 提醒, mate-notice)
export { calendarApi } from './api/modules/calendar'
export type {
  MovieOfDayView, BookOfDayView, CalendarReminder, ReminderCommand,
  CalendarMovieItem, CalendarBookItem, CalendarMode, ReminderRepeat,
} from './types/calendar'
// Stores
export { useAuthStore } from './stores/auth'
export { useAppStore } from './stores/app'
export { useTenantStore } from './stores/tenant'

// Composables
export { useExport } from './composables/useExport'
export { useImport, type ImportResult } from './composables/useImport'
export { useBatch, type BatchResult, type BatchFailure } from './composables/useBatch'

// Utilities
export { encryptPassword } from './utils/crypto'

// Components
export { default as SliderCaptcha } from './components/SliderCaptcha.vue'
