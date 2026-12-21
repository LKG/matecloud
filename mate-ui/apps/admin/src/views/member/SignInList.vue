<template>
  <MatePageCard title="签到记录" description="会员每日签到与连签奖励明细">
    <MateSearchBar @search="handleSearch" @reset="handleReset">
      <MateInput v-model="query.memberId" placeholder="会员 ID" clearable style="width: 220px" @enter="handleSearch">
        <template #prefix><Search :size="14" /></template>
      </MateInput>
      <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" range-separator="至" start-placeholder="开始日期" end-placeholder="结束日期" style="width: 260px" />
    </MateSearchBar>

    <MateTable :columns="columns" :data="rows" :loading="loading" row-key="id" empty-text="暂无签到记录">
      <template #col-points="{ row }">
        <span class="mc-pos">+{{ row.points }}</span>
      </template>
    </MateTable>

    <MatePagination v-model:page-num="query.pageNum" v-model:page-size="query.pageSize" :total="total" @change="loadData" />
  </MatePageCard>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { Search } from 'lucide-vue-next'
import { memberAdminApi, type SignInRecord } from '@matecloud/core'
import {
  MatePageCard, MateTable, MateInput, MateSearchBar, MatePagination, MateMessage, type MateColumn,
} from '@matecloud/ui'

defineOptions({ name: 'MemberSignInList' })

const columns: MateColumn[] = [
  { prop: 'memberName', label: '会员', minWidth: 120 },
  { prop: 'memberId', label: '会员 ID', width: 180 },
  { prop: 'signDate', label: '签到日期', width: 130 },
  { prop: 'continuousDays', label: '连签天数', width: 100 },
  { prop: 'rewardBonus', label: '连签奖励', width: 100 },
  { prop: 'points', label: '获得积分', width: 100 },
]

const loading = ref(false)
const rows = ref<SignInRecord[]>([])
const total = ref(0)
const dateRange = ref<[string, string] | null>(null)
const query = reactive<{ memberId: string; pageNum: number; pageSize: number }>({ memberId: '', pageNum: 1, pageSize: 20 })

async function loadData() {
  loading.value = true
  try {
    const res = await memberAdminApi.pageSignInRecords({
      memberId: query.memberId || undefined,
      beginDate: dateRange.value?.[0],
      endDate: dateRange.value?.[1],
      pageNum: query.pageNum, pageSize: query.pageSize,
    })
    rows.value = res.data.list
    total.value = res.data.total
  } catch (e: any) { MateMessage.error(e?.msg || '加载失败') }
  finally { loading.value = false }
}
function handleSearch() { query.pageNum = 1; loadData() }
function handleReset() { query.memberId = ''; dateRange.value = null; handleSearch() }

onMounted(loadData)
</script>

<style scoped>
.mc-pos { color: var(--mc-color-success, #67c23a); font-weight: 600; }
</style>
