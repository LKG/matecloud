<template>
  <MatePageCard title="登录日志" description="C 端会员登录/注册明细（成功与失败均记录，含 IP / UA）">
    <MateSearchBar @search="handleSearch" @reset="handleReset">
      <MateInput v-model="query.memberId" placeholder="会员 ID" clearable style="width: 200px" @enter="handleSearch">
        <template #prefix><Search :size="14" /></template>
      </MateInput>
      <MateInput v-model="query.mobile" placeholder="手机号" clearable style="width: 160px" @enter="handleSearch" />
      <el-select v-model="query.loginType" placeholder="登录方式" clearable style="width: 130px">
        <el-option v-for="(label, val) in typeMap" :key="val" :label="label" :value="val" />
      </el-select>
      <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" range-separator="至" start-placeholder="开始日期" end-placeholder="结束日期" style="width: 260px" />
    </MateSearchBar>

    <MateTable :columns="columns" :data="rows" :loading="loading" row-key="id" empty-text="暂无登录日志">
      <template #col-member="{ row }">
        <span>{{ row.nickname || '—' }}</span>
        <span v-if="row.memberNo" class="mc-sub">{{ row.memberNo }}</span>
      </template>
      <template #col-loginType="{ row }">
        <MateTag variant="info">{{ typeMap[row.loginType] || row.loginType || '—' }}</MateTag>
      </template>
      <template #col-status="{ row }">
        <MateTag :variant="row.status === 0 ? 'success' : 'danger'">{{ row.status === 0 ? '成功' : '失败' }}</MateTag>
      </template>
      <template #col-failMsg="{ row }">
        <span :class="{ 'mc-neg': row.status === 1 }">{{ row.failMsg || '—' }}</span>
      </template>
    </MateTable>

    <MatePagination v-model:page-num="query.pageNum" v-model:page-size="query.pageSize" :total="total" @change="loadData" />
  </MatePageCard>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { Search } from 'lucide-vue-next'
import { memberAdminApi, type MemberLoginLog } from '@matecloud/core'
import {
  MatePageCard, MateTable, MateInput, MateTag, MateSearchBar, MatePagination, MateMessage, type MateColumn,
} from '@matecloud/ui'

defineOptions({ name: 'MemberLoginLogList' })

const typeMap: Record<string, string> = { PASSWORD: '密码登录', REGISTER: '注册', MOBILE: '手机号登录' }

const columns: MateColumn[] = [
  { prop: 'member', label: '会员', minWidth: 140 },
  { prop: 'mobile', label: '手机号', width: 130 },
  { prop: 'loginType', label: '登录方式', width: 110 },
  { prop: 'clientIp', label: 'IP', width: 140 },
  { prop: 'status', label: '状态', width: 90 },
  { prop: 'failMsg', label: '失败原因', minWidth: 140 },
  { prop: 'createdAt', label: '时间', width: 180 },
]

const loading = ref(false)
const rows = ref<MemberLoginLog[]>([])
const total = ref(0)
const dateRange = ref<[string, string] | null>(null)
const query = reactive<{ memberId: string; mobile: string; loginType?: string; pageNum: number; pageSize: number }>({
  memberId: '', mobile: '', loginType: undefined, pageNum: 1, pageSize: 20,
})

async function loadData() {
  loading.value = true
  try {
    const res = await memberAdminApi.pageLoginLogs({
      memberId: query.memberId || undefined,
      mobile: query.mobile || undefined,
      beginDate: dateRange.value?.[0],
      endDate: dateRange.value?.[1],
      pageNum: query.pageNum, pageSize: query.pageSize,
    })
    let list = res.data.list || []
    if (query.loginType) list = list.filter((r) => r.loginType === query.loginType)
    rows.value = list
    total.value = res.data.total
  } catch (e: any) { MateMessage.error(e?.msg || '加载失败') }
  finally { loading.value = false }
}
function handleSearch() { query.pageNum = 1; loadData() }
function handleReset() { query.memberId = ''; query.mobile = ''; query.loginType = undefined; dateRange.value = null; handleSearch() }

onMounted(loadData)
</script>

<style scoped>
.mc-sub { margin-left: 6px; color: var(--mc-text-tertiary, #909399); font-size: 12px; }
.mc-neg { color: var(--mc-color-danger, #f56c6c); }
</style>
