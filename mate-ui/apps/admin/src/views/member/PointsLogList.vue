<template>
  <MatePageCard title="积分流水" description="会员积分变动明细（仅追加，可追溯余额对账）">
    <MateSearchBar @search="handleSearch" @reset="handleReset">
      <MateInput v-model="query.memberId" placeholder="会员 ID" clearable style="width: 220px" @enter="handleSearch">
        <template #prefix><Search :size="14" /></template>
      </MateInput>
      <el-select v-model="query.changeType" placeholder="变动类型" clearable style="width: 140px">
        <el-option v-for="(label, val) in typeMap" :key="val" :label="label" :value="Number(val)" />
      </el-select>
    </MateSearchBar>

    <MateTable :columns="columns" :data="rows" :loading="loading" row-key="id" empty-text="暂无积分流水">
      <template #col-changeType="{ row }">
        <MateTag :variant="typeVariant(row.changeType)">{{ typeMap[row.changeType] || '其他' }}</MateTag>
      </template>
      <template #col-changePoints="{ row }">
        <span :class="row.changePoints >= 0 ? 'mc-pos' : 'mc-neg'">{{ row.changePoints >= 0 ? '+' : '' }}{{ row.changePoints }}</span>
      </template>
    </MateTable>

    <MatePagination v-model:page-num="query.pageNum" v-model:page-size="query.pageSize" :total="total" @change="loadData" />
  </MatePageCard>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { Search } from 'lucide-vue-next'
import { memberAdminApi, type PointsLog } from '@matecloud/core'
import {
  MatePageCard, MateTable, MateInput, MateTag, MateSearchBar, MatePagination, MateMessage, type MateColumn,
} from '@matecloud/ui'

defineOptions({ name: 'MemberPointsLogList' })

const typeMap: Record<number, string> = { 1: '签到', 2: '购物', 3: '后台调整', 4: '过期', 5: '注册赠送' }
function typeVariant(t: number) { return t === 3 ? 'warning' : t === 4 ? 'info' : 'success' }

const columns: MateColumn[] = [
  { prop: 'memberName', label: '会员', minWidth: 120 },
  { prop: 'memberId', label: '会员 ID', width: 180 },
  { prop: 'changeType', label: '类型', width: 110 },
  { prop: 'changePoints', label: '变动', width: 100 },
  { prop: 'balanceAfter', label: '余额', width: 100 },
  { prop: 'remark', label: '备注', minWidth: 160 },
  { prop: 'createdAt', label: '时间', width: 180 },
]

const loading = ref(false)
const rows = ref<PointsLog[]>([])
const total = ref(0)
const query = reactive<{ memberId: string; changeType?: number; pageNum: number; pageSize: number }>({ memberId: '', changeType: undefined, pageNum: 1, pageSize: 20 })

async function loadData() {
  loading.value = true
  try {
    const res = await memberAdminApi.pagePointsLogs({
      memberId: query.memberId || undefined,
      changeType: query.changeType,
      pageNum: query.pageNum, pageSize: query.pageSize,
    })
    rows.value = res.data.list
    total.value = res.data.total
  } catch (e: any) { MateMessage.error(e?.msg || '加载失败') }
  finally { loading.value = false }
}
function handleSearch() { query.pageNum = 1; loadData() }
function handleReset() { query.memberId = ''; query.changeType = undefined; handleSearch() }

onMounted(loadData)
</script>

<style scoped>
.mc-pos { color: var(--mc-color-success, #67c23a); font-weight: 600; }
.mc-neg { color: var(--mc-color-danger, #f56c6c); font-weight: 600; }
</style>
