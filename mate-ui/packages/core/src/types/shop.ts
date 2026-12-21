// 商城类型定义 (mate-shop, 表前缀 mate_shop_)
// 字段与后端 vip.mate.shop 各上下文视图/命令保持一致。

/** 商品: 1=会员套餐 2=虚拟商品 3=实物商品(预留) */
export type ShopProductType = 1 | 2 | 3

/** 商品/券模板上下架: 1上架/2下架(券: 1启用/2停用) */
export type ShopSaleStatus = 1 | 2

/** 订单状态: 0待支付/1已支付/2已完成/3已取消 */
export type ShopOrderStatus = 0 | 1 | 2 | 3

/** 券实例状态: 1未用/2已用/3过期 */
export type ShopCouponStatus = 1 | 2 | 3

/** 优惠券使用范围: 0=全场 1=指定商品 2=指定品类 */
export type ShopCouponScope = 0 | 1 | 2

/** 券适用用户群体: 0=新老同享 1=仅新用户 2=仅老用户(口径: 有无已支付订单) */
export type ShopCouponUserScope = 0 | 1 | 2

/** 商城商品(mate_shop_product), type=1 为会员套餐 */
export interface ShopProduct {
  id: string
  name: string
  subtitle?: string
  type: ShopProductType
  /** 业务品类(券 scope=2 按此匹配), 如 素材/课程/周边 */
  category?: string
  /** 权益发放键: makeup_card=补签卡(支付成功按件发放) */
  benefitKey?: string
  price: number
  originalPrice?: number
  /** 会员天数(type=1 支付成功后开通 VIP 的天数) */
  durationDays?: number
  pointsGift?: number
  /** 角标文案, 如 超值特惠 */
  tag?: string
  /** 权益标签 JSON 字符串, 如 ["享文档+AI权益"] */
  benefits?: string
  /** 轮播图 JSON 数组字符串, 如 ["a.jpg","b.jpg"] */
  images?: string
  coverUrl?: string
  /** 主视频URL(可选) */
  videoUrl?: string
  detail?: string
  status: ShopSaleStatus
  sort?: number
  sales?: number
  remark?: string
  createdAt?: string
  updatedAt?: string
}

/** 商品新增/编辑命令(后台) */
export interface ShopProductCommand {
  name: string
  subtitle?: string
  type: ShopProductType
  category?: string
  benefitKey?: string
  price: number
  originalPrice?: number
  durationDays?: number
  pointsGift?: number
  tag?: string
  /** 权益标签 JSON 字符串(前端序列化后整体提交) */
  benefits?: string
  /** 轮播图 JSON 数组字符串(coverUrl 为空时后端自动取首图) */
  images?: string
  coverUrl?: string
  videoUrl?: string
  detail?: string
  status?: ShopSaleStatus
  sort?: number
  remark?: string
}

/** 优惠券模板(mate_shop_coupon) */
export interface ShopCouponTemplate {
  id: string
  name: string
  tag?: string
  descText?: string
  /** 1满减券 2折扣券 */
  couponType: 1 | 2
  /** 满减金额 或 折扣率(如 8.5 表示 85 折) */
  discount: number
  minAmount?: number
  maxDiscount?: number
  totalCount?: number
  receivedCount?: number
  perLimit?: number
  /** 0主动领取 1后台定向发放 */
  receiveType?: 0 | 1
  /** 1领取后N天 2固定区间 */
  timeType?: 1 | 2
  days?: number
  startAt?: string
  endAt?: string
  /** 0全场 1指定商品 2指定品类 */
  scope?: ShopCouponScope
  /** 范围值 JSON 字符串(scope=1 商品ID数组 / scope=2 品类数组) */
  scopeValues?: string
  /** 0=新老同享 1=仅新用户 2=仅老用户 */
  userScope?: ShopCouponUserScope
  status: ShopSaleStatus
  createdAt?: string
  updatedAt?: string
}

/** 券模板新增/编辑命令(后台) */
export interface ShopCouponCommand {
  name: string
  tag?: string
  descText?: string
  couponType: 1 | 2
  discount: number
  minAmount?: number
  maxDiscount?: number
  totalCount?: number
  perLimit?: number
  receiveType?: 0 | 1
  timeType?: 1 | 2
  days?: number
  startAt?: string
  endAt?: string
  scope?: ShopCouponScope
  scopeValues?: string
  userScope?: ShopCouponUserScope
  status?: ShopSaleStatus
}

/** 领券中心行(模板 + 我的领取态) */
export interface ShopCouponCenterItem {
  id: string
  name: string
  tag?: string
  descText?: string
  couponType: 1 | 2
  discount: number
  minAmount?: number
  maxDiscount?: number
  timeType?: 1 | 2
  days?: number
  startAt?: string
  endAt?: string
  /** 0=新老同享 1=仅新用户 2=仅老用户(后端领取时校验, 影响 canReceive) */
  userScope?: ShopCouponUserScope
  receivedByMe: number
  canReceive: boolean
}

/** 会员券实例(mate_shop_member_coupon) */
export interface ShopMemberCoupon {
  id: string
  couponId: string
  code: string
  name: string
  couponType: 1 | 2
  discount: number
  minAmount?: number
  maxDiscount?: number
  scope?: ShopCouponScope
  scopeValues?: string
  /** 1领取 2后台发放 */
  source?: 1 | 2
  status: ShopCouponStatus
  expireAt?: string
  orderId?: string
  usedAt?: string
  createdAt?: string
}

/** 购物车行(CartService.CartView) */
export interface ShopCartItem {
  cartId: string
  productId: string
  productName: string
  coverUrl?: string
  productType?: ShopProductType
  price: number
  quantity: number
  /** 1勾选 0未选 */
  selected: 0 | 1
  /** 商品是否仍可售(下架/删除=false) */
  valid: boolean
  subtotal: number
}

/** 订单明细快照(ItemView) */
export interface ShopOrderItem {
  id: string
  productId: string
  productName: string
  productType?: ShopProductType
  durationDays?: number
  coverUrl?: string
  price: number
  quantity: number
  subtotal: number
}

/** 订单视图(OrderQueryService.OrderView; C 端 memberName 为空) */
export interface ShopOrder {
  id: string
  orderNo: string
  memberName?: string
  productType?: ShopProductType
  totalAmount: number
  discountAmount: number
  payAmount: number
  payType?: string
  status: ShopOrderStatus
  statusText?: string
  memberCouponId?: string
  pointsGift?: number
  payAt?: string
  finishAt?: string
  cancelAt?: string
  cancelReason?: string
  expireAt?: string
  remark?: string
  createdAt?: string
  items: ShopOrderItem[]
}

/** 结算页券试算行(CheckoutCoupon) */
export interface ShopCheckoutCoupon {
  memberCouponId: string
  code: string
  name: string
  couponType: 1 | 2
  discount: number
  minAmount?: number
  maxDiscount?: number
  expireAt?: string
  /** 本单预计抵扣(0=不可用) */
  trialDiscount: number
}

/** 下单命令明细 */
export interface ShopOrderItemCommand {
  productId: string
  quantity?: number
}

/** 下单命令: items 为空则取购物车勾选行 */
export interface ShopOrderCreateCommand {
  items?: ShopOrderItemCommand[]
  memberCouponId?: string
  remark?: string
}

/** 下单结果(前端据此拉起支付) */
export interface ShopOrderResult {
  orderId: string
  orderNo: string
  payAmount: number
  expireAt: string
}
