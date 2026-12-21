import { client } from '../client'
import type { Result } from '../../types/result'
import type {
  MovieOfDayView, BookOfDayView, CalendarReminder, ReminderCommand,
} from '../../types/calendar'

// Re-export domain types so views import from one place.
export type {
  MovieOfDayView, BookOfDayView, CalendarReminder, ReminderCommand,
  CalendarMovieItem, CalendarBookItem, CalendarMode, ReminderRepeat,
} from '../../types/calendar'

/** localStorage 键: 公共挂历页的 C 端会员会话(与后台 admin 的 mate_token 隔离)。 */
export const MEMBER_TOKEN_KEY = 'mate_member_token'
export const MEMBER_TOKEN_NAME_KEY = 'mate_member_token_name'

/**
 * 提醒接口以独立 member token 鉴权(member realm)。返回显式鉴权头后,
 * client.ts 拦截器会尊重它而不用后台 mate_token 覆盖; 未登录则空头(后端 401)。
 */
function memberAuth(): { headers: Record<string, string> } {
  const t = typeof localStorage !== 'undefined' ? localStorage.getItem(MEMBER_TOKEN_KEY) : null
  if (!t) return { headers: {} }
  const name = (typeof localStorage !== 'undefined' && localStorage.getItem(MEMBER_TOKEN_NAME_KEY)) || 'Authorization'
  return { headers: { [name]: t.startsWith('Bearer ') ? t : `Bearer ${t}` } }
}

/**
 * 公共挂历页 API — 对齐 mate-notice CalendarMovieController / CalendarReminderController。
 * 电影/图书今日推荐为公共接口(匿名可读); 提醒接口需登录身份(网关注入 X-User-Id)。
 */
export const calendarApi = {
  /** 当天(或指定 date=yyyy-MM-dd)电影推荐 */
  movieToday: (date?: string) =>
    client.get<any, Result<MovieOfDayView>>('/calendar/movie/today', { params: { date } }),

  /** 当天(或指定 date)图书推荐 */
  bookToday: (date?: string) =>
    client.get<any, Result<BookOfDayView>>('/calendar/book/today', { params: { date } }),

  // ---- 提醒(需会员登录, 携带 member token) ----
  listReminders: (params?: { year?: number; month?: number }) =>
    client.get<any, Result<CalendarReminder[]>>('/calendar/reminder/list', { params, ...memberAuth() }),

  createReminder: (data: ReminderCommand) =>
    client.post<any, Result<CalendarReminder>>('/calendar/reminder', data, memberAuth()),

  updateReminder: (id: string, data: ReminderCommand) =>
    client.put<any, Result<CalendarReminder>>(`/calendar/reminder/${id}`, data, memberAuth()),

  toggleReminder: (id: string) =>
    client.put<any, Result<CalendarReminder>>(`/calendar/reminder/${id}/toggle`, null, memberAuth()),

  deleteReminder: (id: string) =>
    client.delete<any, Result<void>>(`/calendar/reminder/${id}`, memberAuth()),
}
