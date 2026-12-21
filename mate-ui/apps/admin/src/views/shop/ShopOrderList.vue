<template>
  <MatePageCard title="商城订单" description="在线下单 / 模拟支付 / 发货关闭(虚拟与会员单支付即完成)">
    <MateSearchBar @search="loadData" @reset="handleReset">
      <MateInput v-model="query.keyword" placeholder="订单号 / 会员名 / 商品名" clearable style="width: 240px" @enter="loadData">
        <template #prefix><Search :size="14" /></template>
      </MateInput>
      <el-select v-model="query.status" placeholder="状态" clearable style="width: 120px">
        <el-option label="待支付" :value="0" /><el-option label="已支付" :value="1" />
        <el-option label="已完成" :value="2" /><el-option label="已取消" :value="3" />
      </el-select>
    </MateSearchBar>

    <MateTable :columns="columns" :data="rows" :loading="loading" row-key="id" :action-width="180" action-label="操作" empty-text="暂无订单">
      <template #col-productType="{ row }">
        <MateTag :variant="row.productType === 1 ? 'warning' : row.productType === 2 ? 'primary' : 'info'">{{ typeLabel(row.productType) }}</MateTag>
      </template>
      <template #col-payAmount="{ row }">
        <span class="so-pay">¥{{ row.payAmount }}</span>
        <s v-if="Number(row.discountAmount) > 0" class="so-total">¥{{ row.totalAmount }}</s>
      </template>
      <template #col-status="{ row }">
        <MateTag :variant="statusVariant(row.status)" dot>{{ row.statusText || statusLabel(row.status) }}</MateTag>
      </template>
      <template #actions="{ row }">
        <button v-permission="'shop:order:detail'" class="mc-action-btn" @click="openDetail(row)">详情</button>
        <button v-if="row.status === 1" v-permission="'shop:order:ship'" class="mc-action-btn" @click="handleShip(row)">发货</button>
        <button v-if="row.status === 0 || row.status === 1" v-permission="'shop:order:close'" class="mc-action-btn mc-action-btn--danger" @click="handleClose(row)">关闭</button>
      </template>
    </MateTable>

    <el-drawer v-model="detailVisible" title="订单详情" size="620px">
      <template v-if="detail">
        <el-descriptions :column="2" size="small" border>
          <el-descriptions-item label="订单号">{{ detail.orderNo }}</el-descriptions-item>
          <el-descriptions-item label="会员">{{ detail.memberName || '-' }}</el-descriptions-item>
          <el-descriptions-item label="状态">{{ detail.statusText || statusLabel(detail.status) }}</el-descriptions-item>
          <el-descriptions-item label="类型">{{ typeLabel(detail.productType) }}</el-descriptions-item>
          <el-descriptions-item label="总额">¥{{ detail.totalAmount }}</el-descriptions-item>
          <el-descriptions-item label="优惠">-¥{{ detail.discountAmount }}</el-descriptions-item>
          <el-descriptions-item label="实付">¥{{ detail.payAmount }}</el-descriptions-item>
          <el-descriptions-item label="支付方式">{{ detail.payType || '-' }}</el-descriptions-item>
          <el-descriptions-item label="下单时间">{{ fmt(detail.createdAt) }}</el-descriptions-item>
          <el-descriptions-item label="支付时间">{{ fmt(detail.payAt) }}</el-descriptions-item>
          <el-descriptions-item label="支付截止">{{ fmt(detail.expireAt) }}</el-descriptions-item>
          <el-descriptions-item label="赠送积分">{{ detail.pointsGift ?? 0 }}</el-descriptions-item>
          <el-descriptions-item v-if="detail.cancelAt" label="取消时间">{{ fmt(detail.cancelAt) }}</el-descriptions-item>
          <el-descriptions-item v-if="detail.cancelReason" label="取消原因">{{ detail.cancelReason }}</el-descriptions-item>
          <el-descriptions-item v-if="detail.remark" label="备注" :span="2">{{ detail.remark }}</el-descriptions-item>
        </el-descriptions>
        <el-table :data="detail.items" size="small" class="so-items">
          <el-table-column prop="productName" label="商品" min-width="160" />
          <el-table-column prop="price" label="单价" width="90" />
          <el-table-column prop="quantity" label="数量" width="70" />
          <el-table-column prop="durationDays" label="会员天数" width="90" />
          <el-table-column prop="subtotal" label="小计" width="90" />
        </el-table>
      </template>
    </el-drawer>
  </MatePageCard>
</template>

<script setup lang="ts">
import { reactive, ref, onMounted } from 'vue'
import { Search } from 'lucide-vue-next'
import { shopAdminApi, type ShopOrder } from '@matecloud/core'
import {
  MatePageCard, MateTable, MateInput, MateTag, MateSearchBar, MateMessage, type MateColumn,
} from '@matecloud/ui'

defineOptions({ name: 'ShopOrderList' })

const columns: MateColumn[] = [
  { prop: 'orderNo', label: '订单号', minWidth: 170 },
  { prop: 'memberName', label: '会员', width: 120 },
  { prop: 'productType', label: '类型', width: 100 },
  { prop: 'payAmount', label: '实付/总额', width: 140 },
  { prop: 'status', label: '状态', width: 100 },
  { prop: 'createdAt', label: '下单时间', width: 150, type: 'datetime' },
  { prop: 'payAt', label: '支付时间', width: 150, type: 'datetime' },
]

function typeLabel(t?: number) { return t === 1 ? '会员套餐' : t === 2 ? '虚拟商品' : t === 3 ? '实物商品' : '-' }
function statusLabel(s: number) { return ['待支付', '已支付', '已完成', '已取消'][s] || '-' }
function statusVariant(s: number) { return s === 0 ? 'warning' : s === 1 ? 'primary' : s === 2 ? 'success' : 'info' }
function fmt(v?: string) { return v ? String(v).replace('T', ' ').slice(0, 19) : '-' }

const loading = ref(false)
const rows = ref<ShopOrder[]>([])
const query = reactive<{ keyword: string; status?: number }>({ keyword: '', status: undefined })

async function loadData() {
  loading.value = true
  try {
    const res = await shopAdminApi.listOrders({ keyword: query.keyword || undefined, status: query.status })
    rows.value = res.data
  } catch (e: any) { MateMessage.error(e?.msg || '加载失败') }
  finally { loading.value = false }
}
function handleReset() { query.keyword = ''; query.status = undefined; loadData() }

// ---- 详情 ----
const detailVisible = ref(false)
const detail = ref<ShopOrder | null>(null)
async function openDetail(row: ShopOrder) {
  try {
    const res = await shopAdminApi.orderDetail(row.id)
    detail.value = res.data
    detailVisible.value = true
  } catch (e: any) { MateMessage.error(e?.msg || '加载详情失败') }
}

async function handleShip(row: ShopOrder) {
  try {
    await shopAdminApi.shipOrder(row.id)
    MateMessage.success('已发货(订单完成)')
    loadData()
  } catch (e: any) { MateMessage.error(e?.msg || '操作失败') }
}

async function handleClose(row: ShopOrder) {
  try {
    await shopAdminApi.closeOrder(row.id, '后台关闭')
    MateMessage.success('已关闭(用券订单将退回券)')
    loadData()
  } catch (e: any) { MateMessage.error(e?.msg || '操作失败') }
}

onMounted(loadData)
</script>

<style scoped>
.so-pay { color: #f56c6c; font-weight: 600; }
.so-total { margin-left: 6px; color: #b3b3b3; font-size: 12px; }
.so-items { margin-top: 14px; }
</style>
