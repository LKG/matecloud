import { client } from '../client'
import { memberHeaders } from '../memberSession'
import type { Result, PageResult } from '../../types/result'
import type {
  ShopProduct, ShopProductCommand, ShopCouponTemplate, ShopCouponCommand,
  ShopCouponCenterItem, ShopMemberCoupon, ShopCartItem,
  ShopOrder, ShopOrderCreateCommand, ShopOrderResult, ShopCheckoutCoupon,
} from '../../types/shop'

// Re-export the domain types so views can import everything from one module.
export type {
  ShopProduct, ShopProductCommand, ShopCouponTemplate, ShopCouponCommand,
  ShopCouponCenterItem, ShopMemberCoupon, ShopCartItem,
  ShopOrder, ShopOrderItem, ShopOrderCreateCommand, ShopOrderItemCommand,
  ShopOrderResult, ShopCheckoutCoupon,
  ShopProductType, ShopSaleStatus, ShopOrderStatus, ShopCouponStatus,
  ShopCouponScope, ShopCouponUserScope,
} from '../../types/shop'

type Q = Record<string, any>

// ── C 端商品 /shop/products (免登录浏览) ──────────────────────────────────────
export const shopProductApi = {
  /** 上架列表, type/category 可选(1=会员套餐)。 */
  list: (type?: number, category?: string) =>
    client.get<any, Result<ShopProduct[]>>('/shop/products', { params: { type, category } }),
  detail: (id: string) => client.get<any, Result<ShopProduct>>(`/shop/products/${id}`),
}

// ── C 端购物车 /shop/cart (会员态) ────────────────────────────────────────────
export const shopCartApi = {
  list: (memberId?: string) => client.get<any, Result<ShopCartItem[]>>('/shop/cart', { params: { memberId }, ...memberHeaders() }),
  add: (productId: string, quantity = 1, memberId?: string) =>
    client.post<any, Result<void>>('/shop/cart', { productId, quantity }, { params: { memberId }, ...memberHeaders() }),
  update: (cartId: string, data: { quantity?: number; selected?: 0 | 1 }, memberId?: string) =>
    client.put<any, Result<void>>(`/shop/cart/${cartId}`, data, { params: { memberId }, ...memberHeaders() }),
  remove: (cartId: string, memberId?: string) =>
    client.delete<any, Result<void>>(`/shop/cart/${cartId}`, { params: { memberId }, ...memberHeaders() }),
}

// ── C 端优惠券 /shop/coupons (会员态) ─────────────────────────────────────────
export const shopCouponApi = {
  /** 领券中心(可领模板 + 我已领数)。 */
  center: (memberId?: string) => client.get<any, Result<ShopCouponCenterItem[]>>('/shop/coupons/center', { params: { memberId }, ...memberHeaders() }),
  /** 领取, 返回券实例ID。 */
  receive: (couponId: string, memberId?: string) =>
    client.post<any, Result<string>>(`/shop/coupons/${couponId}/receive`, null, { params: { memberId }, ...memberHeaders() }),
  /** 我的券包, status: 1未用/2已用/3过期, 不传=全部。 */
  mine: (status?: number, memberId?: string) =>
    client.get<any, Result<ShopMemberCoupon[]>>('/shop/coupons/mine', { params: { status, memberId }, ...memberHeaders() }),
}

// ── C 端订单 /shop/orders (会员态) ────────────────────────────────────────────
export const shopOrderApi = {
  create: (data: ShopOrderCreateCommand, memberId?: string) =>
    client.post<any, Result<ShopOrderResult>>('/shop/orders', data, { params: { memberId }, ...memberHeaders() }),
  /** 我的订单, status: 0待支付/1已支付/2已完成/3已取消。 */
  listMine: (status?: number, memberId?: string) =>
    client.get<any, Result<ShopOrder[]>>('/shop/orders', { params: { status, memberId }, ...memberHeaders() }),
  /** 结算页券试算(基于整单金额与商品范围)。 */
  checkoutCoupons: (totalAmount: number, productIds: string[], memberId?: string) =>
    client.get<any, Result<ShopCheckoutCoupon[]>>('/shop/orders/checkout-coupons', {
      params: { totalAmount, productIds: productIds.join(','), memberId }, ...memberHeaders(),
    }),
  detail: (id: string, memberId?: string) =>
    client.get<any, Result<ShopOrder>>(`/shop/orders/${id}`, { params: { memberId }, ...memberHeaders() }),
  /** 模拟支付 + 履约(开VIP/核销券/赠积分)。 */
  pay: (id: string, payType?: string, memberId?: string) =>
    client.post<any, Result<ShopOrder>>(`/shop/orders/${id}/pay`, null, { params: { payType, memberId }, ...memberHeaders() }),
  cancel: (id: string, memberId?: string) =>
    client.post<any, Result<void>>(`/shop/orders/${id}/cancel`, null, { params: { memberId }, ...memberHeaders() }),
}

// ── 后台管理 /shop/admin (admin 会话 + shop:* 权限) ───────────────────────────
export const shopAdminApi = {
  // 商品
  pageProducts: (params?: Q) => client.get<any, Result<PageResult<ShopProduct>>>('/shop/admin/products', { params }),
  createProduct: (data: ShopProductCommand) => client.post<any, Result<string>>('/shop/admin/products', data),
  updateProduct: (id: string, data: ShopProductCommand) => client.put<any, Result<void>>(`/shop/admin/products/${id}`, data),
  changeProductStatus: (id: string, status: number) =>
    client.put<any, Result<void>>(`/shop/admin/products/${id}/status`, null, { params: { status } }),
  deleteProduct: (id: string) => client.delete<any, Result<void>>(`/shop/admin/products/${id}`),
  /** 已使用品类去重列表(商品表单候选/券 scope=2 选择器)。 */
  listCategories: () => client.get<any, Result<string[]>>('/shop/admin/products/categories'),

  // 优惠券
  listCoupons: (keyword?: string) => client.get<any, Result<ShopCouponTemplate[]>>('/shop/admin/coupons', { params: { keyword } }),
  createCoupon: (data: ShopCouponCommand) => client.post<any, Result<string>>('/shop/admin/coupons', data),
  updateCoupon: (id: string, data: ShopCouponCommand) => client.put<any, Result<void>>(`/shop/admin/coupons/${id}`, data),
  changeCouponStatus: (id: string, status: number) =>
    client.put<any, Result<void>>(`/shop/admin/coupons/${id}/status`, null, { params: { status } }),
  deleteCoupon: (id: string) => client.delete<any, Result<void>>(`/shop/admin/coupons/${id}`),
  /** 定向发券, 返回实发张数。 */
  grantCoupon: (id: string, memberIds: string[]) =>
    client.post<any, Result<number>>(`/shop/admin/coupons/${id}/grant`, { memberIds }),

  // 订单
  listOrders: (params?: Q) => client.get<any, Result<ShopOrder[]>>('/shop/admin/orders', { params }),
  orderDetail: (id: string) => client.get<any, Result<ShopOrder>>(`/shop/admin/orders/${id}`),
  shipOrder: (id: string) => client.post<any, Result<void>>(`/shop/admin/orders/${id}/ship`),
  closeOrder: (id: string, reason?: string) =>
    client.post<any, Result<void>>(`/shop/admin/orders/${id}/close`, null, { params: { reason } }),
}

/** Aggregated shop API namespace. */
export const shopApi = {
  product: shopProductApi,
  cart: shopCartApi,
  coupon: shopCouponApi,
  order: shopOrderApi,
  admin: shopAdminApi,
}
