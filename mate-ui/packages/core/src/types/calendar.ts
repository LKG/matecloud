// 公共挂历页日历内容/提醒类型 — 对齐 mate-notice CalendarMovie/Book/Reminder 视图

/** 推荐命中模式: 纪念日 / 每日一荐兜底 / 空态 */
export type CalendarMode = 'ANNIVERSARY' | 'DAILY' | 'EMPTY'

/** 电影推荐条目 (对齐 ICalendarMovieQueryService.MovieItem) */
export interface CalendarMovieItem {
  rankNo: number
  movieName: string
  director?: string
  firstReleaseDate?: string
  region?: string
  doubanScore?: number
  summary?: string
  calendarCopy?: string
  doubanUrl?: string
  /** 距今年数(纪念日模式有值, 兜底为 null) */
  anniversaryYears?: number | null
}

/** 图书推荐条目 (对齐 ICalendarBookQueryService.BookItem) */
export interface CalendarBookItem {
  rankNo: number
  bookName: string
  author?: string
  firstPublishDate?: string
  region?: string
  doubanScore?: number
  summary?: string
  calendarCopy?: string
  doubanUrl?: string
  anniversaryYears?: number | null
}

export interface MovieOfDayView {
  date: string
  mode: CalendarMode
  message: string
  movies: CalendarMovieItem[]
}

export interface BookOfDayView {
  date: string
  mode: CalendarMode
  message: string
  books: CalendarBookItem[]
}

export type ReminderRepeat = 'NONE' | 'DAILY' | 'WEEKLY' | 'MONTHLY' | 'YEARLY'

/** 日历提醒 (对齐 CalendarReminderPO) */
export interface CalendarReminder {
  id: string
  userId: string
  title: string
  content?: string | null
  remindDate: string
  remindTime?: string | null
  repeatType: ReminderRepeat
  color?: string | null
  done: number
  createdAt?: string
  updatedAt?: string
}

/** 新建/更新提醒入参 */
export interface ReminderCommand {
  title: string
  content?: string | null
  remindDate: string
  remindTime?: string | null
  repeatType?: ReminderRepeat
  color?: string | null
}
