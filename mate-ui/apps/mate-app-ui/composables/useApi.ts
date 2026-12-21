// 会员端 API 层: $fetch 封装(不直接用 core 的 axios client —— 其绑定
// localStorage, 无法在 SSR 运行)。类型复用 @matecloud/core(仅类型导入)。
import type {
  Member, MemberAuthResult, MemberLevel, MemberProfileCommand,
  ShopProduct, ShopCartItem, ShopCouponCenterItem, ShopMemberCoupon,
  ShopOrder, ShopOrderResult, ShopCheckoutCoupon, ShopOrderCreateCommand,
  CalendarReminder, ReminderCommand, CmsWallpaper, CmsNav,
} from '@matecloud/core'

interface ApiResult<T> { success: boolean; code?: string; msg?: string; data: T; repData?: any }

/** C 端首页日历卡: 月度签到日条目(mate-member /member/sign-ins, isMakeup=1 为补签) */
export interface MemberSignInDay { date: string; points?: number; continuousDays?: number; isMakeup?: number }

/** 日历卡每日推荐(mate-notice /calendar/{movie|book}/today, 匿名可读) */
export interface CalendarItem { rankNo?: number; bookName?: string; movieName?: string; author?: string; director?: string; region?: string; firstReleaseDate?: string; firstPublishDate?: string; doubanScore?: number; summary?: string; calendarCopy?: string; doubanUrl?: string; anniversaryYears?: number; mode?: string }
export interface CalendarOfDay { date: string; mode: string; message?: string; books?: CalendarItem[]; movies?: CalendarItem[] }

export function useApi() {
  const { authHeader } = useMemberSession()
  const cfg = useRuntimeConfig()
  const isServer = import.meta.server

  // SSR: 绝对地址直连后端并转发浏览器 cookie; 浏览器侧走同源 /api/v1(nitro 反代)
  const baseURL = isServer ? `${cfg.apiTarget}/api/v1` : '/api/v1'
  const fwdHeaders: Record<string, string> = {}
  if (isServer) {
    const cookie = useRequestHeaders(['cookie']).cookie
    if (cookie) fwdHeaders.cookie = cookie
  }

  async function call<T>(path: string, opts: any = {}): Promise<T> {
    let body: ApiResult<T>
    try {
      body = await $fetch<ApiResult<T>>(path, {
        baseURL,
        retry: 0,
        ...opts,
        headers: { ...fwdHeaders, ...authHeader(), ...(opts.headers || {}) },
      })
    } catch (e: any) {
      const msg = e?.data?.msg || e?.message || '网络异常, 请稍后重试'
      throw createError({ statusCode: 500, message: msg })
    }
    if (body && body.success === false) {
      // 会员会话失效: 前端层清理, 由页面守卫引导重新登录
      if (body.code === 'SECB001' || body.code === 'SECB002') clearMemberSessionOnce()
      throw new Error(body.msg || `请求失败(${body.code})`)
    }
    // 验证码接口返回 captcha-plus 原生 repData 包裹
    return (body?.repData ?? body?.data) as T
  }

  return {
    // ---- 会员 ----
    memberLogin: (data: any) => call<MemberAuthResult>('/member/auth/login', { method: 'POST', body: data }),
    memberRegister: (data: any) => call<MemberAuthResult>('/member/auth/register', { method: 'POST', body: data }),
    memberSendSms: (mobile: string) => call<void>('/member/auth/sms', { method: 'POST', body: { mobile } }),
    memberLogout: () => call<void>('/member/auth/logout', { method: 'POST' }),
    memberInfo: () => call<Member>('/member/info'),
    memberLevels: () => call<MemberLevel[]>('/member/levels'),
    memberUpdateProfile: (data: MemberProfileCommand) => call<Member>('/member/profile', { method: 'PUT', body: data }),
    memberChangePassword: (oldPassword: string, newPassword: string) =>
      call<void>('/member/password', { method: 'PUT', body: { oldPassword, newPassword } }),
    memberSignIn: () => call<any>('/member/sign-in', { method: 'POST' }),
    memberSignInCalendar: (month?: string) =>
      call<MemberSignInDay[]>('/member/sign-ins', { query: month ? { month } : {} }),
    /** 补签: 消耗 1 张补签卡回填本月漏签日 */
    memberSignInMakeup: (date: string) =>
      call<any>('/member/sign-in/makeup', { method: 'POST', body: { date } }),
    /** 积分兑换补签卡(200 分/张) */
    memberMakeupExchange: () =>
      call<{ cards: number; costPoints: number; pointsBalance: number; makeupCards: number }>('/member/makeup-card/exchange', { method: 'POST' }),

    // ---- 公共挂历推荐(匿名, SSR 可取) ----
    calendarMovie: (date?: string) => call<CalendarOfDay>('/calendar/movie/today', { query: date ? { date } : {} }),
    calendarBook: (date?: string) => call<CalendarOfDay>('/calendar/book/today', { query: date ? { date } : {} }),

    // ---- 挂历提醒(member realm, authHeader 已携带会员 token) ----
    reminderList: (year?: number, month?: number) =>
      call<CalendarReminder[]>('/calendar/reminder/list', { query: year ? { year, month } : {} }),
    reminderCreate: (data: ReminderCommand) => call<CalendarReminder>('/calendar/reminder', { method: 'POST', body: data }),
    reminderUpdate: (id: string, data: ReminderCommand) => call<CalendarReminder>(`/calendar/reminder/${id}`, { method: 'PUT', body: data }),
    reminderToggle: (id: string) => call<CalendarReminder>(`/calendar/reminder/${id}/toggle`, { method: 'PUT' }),
    reminderDelete: (id: string) => call<void>(`/calendar/reminder/${id}`, { method: 'DELETE' }),

    // ---- 商城商品(公开, SSR 可取) ----
    products: (type?: number, category?: string) => call<ShopProduct[]>('/shop/products', { query: { ...(type ? { type } : {}), ...(category ? { category } : {}) } }),
    product: (id: string) => call<ShopProduct>(`/shop/products/${id}`),

    // ---- CMS 首页壁纸/导航(公开, 仅 status=1, SSR 可取) ----
    cmsWallpapers: () => call<CmsWallpaper[]>('/cms/wallpapers'),
    cmsNavs: () => call<CmsNav[]>('/cms/navs'),

    // ---- 购物车 ----
    cartList: () => call<ShopCartItem[]>('/shop/cart'),
    cartAdd: (productId: string, quantity = 1) => call<void>('/shop/cart', { method: 'POST', body: { productId, quantity } }),
    cartUpdate: (cartId: string, data: { quantity?: number; selected?: 0 | 1 }) => call<void>(`/shop/cart/${cartId}`, { method: 'PUT', body: data }),
    cartRemove: (cartId: string) => call<void>(`/shop/cart/${cartId}`, { method: 'DELETE' }),

    // ---- 优惠券 ----
    couponCenter: () => call<ShopCouponCenterItem[]>('/shop/coupons/center'),
    couponReceive: (couponId: string) => call<string>(`/shop/coupons/${couponId}/receive`, { method: 'POST' }),
    couponMine: (status?: number) => call<ShopMemberCoupon[]>('/shop/coupons/mine', { query: status != null ? { status } : {} }),

    // ---- 订单 ----
    orderCreate: (data: ShopOrderCreateCommand) => call<ShopOrderResult>('/shop/orders', { method: 'POST', body: data }),
    orderMine: (status?: number) => call<ShopOrder[]>('/shop/orders', { query: status != null ? { status } : {} }),
    orderCheckoutCoupons: (totalAmount: number, productIds: string[]) =>
      call<ShopCheckoutCoupon[]>('/shop/orders/checkout-coupons', { query: { totalAmount, productIds: productIds.join(',') } }),
    orderDetail: (id: string) => call<ShopOrder>(`/shop/orders/${id}`),
    orderPay: (id: string, payType = 'MOCK') => call<ShopOrder>(`/shop/orders/${id}/pay`, { method: 'POST', query: { payType } }),
    orderCancel: (id: string) => call<void>(`/shop/orders/${id}/cancel`, { method: 'POST' }),

    // ---- 图形滑块验证码(captcha-plus blockPuzzle, 注册用) ----
    captchaGet: () => call<{ originalImageBase64: string; jigsawImageBase64: string; token: string; secretKey: string }>('/auth/captcha/get', { query: { captchaType: 'blockPuzzle' } }),
    captchaCheck: (payload: { captchaType: string; token: string; pointJson: string }) =>
      call<{ result: boolean; captchaVerification?: string }>('/auth/captcha/check', { method: 'POST', body: payload }),
  }
}

/** 会话失效时就地清 cookie(useCookie 可直接写 null)。 */
function clearMemberSessionOnce() {
  const { clear } = useMemberSession()
  clear()
}

export type { Member, ShopProduct, ShopCartItem, ShopCouponCenterItem, ShopMemberCoupon, ShopOrder, ShopCheckoutCoupon, CmsWallpaper, CmsNav }
