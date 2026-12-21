// 会员登录守卫: cookie 无 token → 跳登录页并携带 redirect。
export default defineNuxtRouteMiddleware((to) => {
  const token = useCookie<string | null>('mate_member_token')
  if (!token.value) {
    return navigateTo('/login?redirect=' + encodeURIComponent(to.fullPath))
  }
})
