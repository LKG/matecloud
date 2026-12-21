<template>
  <MatePageCard title="优惠券管理" description="满减/折扣券模板、领取规则与定向发放">
    <MateSearchBar @search="loadData" @reset="query.keyword = ''; loadData()">
      <MateInput v-model="query.keyword" placeholder="券名称" clearable style="width: 220px" @enter="loadData">
        <template #prefix><Search :size="14" /></template>
      </MateInput>
      <el-button type="primary" v-permission="'shop:coupon:add'" @click="openEdit()">
        <Plus :size="14" style="margin-right: 4px" />新增优惠券
      </el-button>
    </MateSearchBar>

    <MateTable :columns="columns" :data="rows" :loading="loading" row-key="id" :action-width="220" action-label="操作" empty-text="暂无优惠券">
      <template #col-couponType="{ row }">
        <MateTag :variant="row.couponType === 1 ? 'danger' : 'warning'">{{ row.couponType === 1 ? '满减券' : '折扣券' }}</MateTag>
      </template>
      <template #col-discount="{ row }">
        <span class="sc-discount">{{ row.couponType === 1 ? `¥${row.discount}` : `${row.discount}折` }}</span>
        <span v-if="row.minAmount" class="sc-cond">满¥{{ row.minAmount }}</span>
        <span v-if="row.couponType === 2 && row.maxDiscount" class="sc-cond">最高减¥{{ row.maxDiscount }}</span>
      </template>
      <template #col-received="{ row }">
        {{ row.receivedCount ?? 0 }} / {{ row.totalCount === 0 ? '不限' : row.totalCount }}
      </template>
      <template #col-validity="{ row }">
        {{ row.timeType === 2 ? `${fmt(row.startAt)} ~ ${fmt(row.endAt)}` : `领取后${row.days ?? '-'}天` }}
      </template>
      <template #col-status="{ row }">
        <MateTag :variant="row.status === 1 ? 'success' : 'info'" dot>{{ row.status === 1 ? '启用' : '停用' }}</MateTag>
      </template>
      <template #actions="{ row }">
        <button v-permission="'shop:coupon:edit'" class="mc-action-btn" @click="openEdit(row)">编辑</button>
        <button v-permission="'shop:coupon:edit'" class="mc-action-btn" @click="toggleStatus(row)">{{ row.status === 1 ? '停用' : '启用' }}</button>
        <button v-permission="'shop:coupon:grant'" class="mc-action-btn" @click="openGrant(row)">发放</button>
        <button v-permission="'shop:coupon:delete'" class="mc-action-btn mc-action-btn--danger" @click="handleDelete(row)">删除</button>
      </template>
    </MateTable>

    <MateDialog v-model="editVisible" :title="form.id ? '编辑优惠券' : '新增优惠券'" :submitting="submitting" width="640px" @submit="handleSubmit">
      <MateForm ref="formRef" :schema="schema" :model-value="form" label-position="top" @update:model-value="(v: any) => Object.assign(form, v)" />
    </MateDialog>

    <MateDialog v-model="grantVisible" :title="`定向发券 - ${grantTarget?.name || ''}`" :submitting="submitting" width="480px" @submit="handleGrant">
      <el-form label-position="top">
        <el-form-item label="会员ID列表(逗号或换行分隔)">
          <el-input v-model="grantIds" type="textarea" :rows="5" placeholder="如: 1001, 1002 或每行一个会员ID" />
        </el-form-item>
      </el-form>
      <div class="sc-grant-tip">发放的券实例来源标记为后台发放, 立即生效并按券模板规则计算到期时间。</div>
    </MateDialog>
  </MatePageCard>
</template>

<script setup lang="ts">
import { reactive, ref, onMounted } from 'vue'
import { Search, Plus } from 'lucide-vue-next'
import { shopAdminApi, type ShopCouponTemplate, type ShopCouponCommand } from '@matecloud/core'
import {
  MatePageCard, MateTable, MateInput, MateTag, MateSearchBar,
  MateDialog, MateForm, MateMessage, type MateColumn, type FormSchema,
} from '@matecloud/ui'

defineOptions({ name: 'ShopCouponList' })

const columns: MateColumn[] = [
  { prop: 'name', label: '券名称', minWidth: 150 },
  { prop: 'couponType', label: '类型', width: 90 },
  { prop: 'discount', label: '优惠力度', minWidth: 170 },
  { prop: 'received', label: '领取/发行', width: 110 },
  { prop: 'perLimit', label: '每人限领', width: 90 },
  { prop: 'validity', label: '有效期', minWidth: 190 },
  { prop: 'status', label: '状态', width: 80 },
]

function fmt(v?: string) { return v ? String(v).replace('T', ' ').slice(0, 16) : '-' }

const loading = ref(false)
const rows = ref<ShopCouponTemplate[]>([])
const query = reactive<{ keyword: string }>({ keyword: '' })

async function loadData() {
  loading.value = true
  try {
    const res = await shopAdminApi.listCoupons(query.keyword || undefined)
    rows.value = res.data
  } catch (e: any) { MateMessage.error(e?.msg || '加载失败') }
  finally { loading.value = false }
}

// ---- 新增/编辑 ----
const editVisible = ref(false)
const submitting = ref(false)
const formRef = ref<InstanceType<typeof MateForm>>()
const form = reactive<Record<string, any>>({})
const schema: FormSchema[] = [
  { field: 'name', label: '券名称', type: 'input', span: 12, rules: [{ required: true, message: '请输入券名称', trigger: 'blur' }] },
  { field: 'tag', label: '角标文案', type: 'input', span: 12, placeholder: '如: 新人专享' },
  { field: 'descText', label: '使用说明', type: 'input', span: 24 },
  {
    field: 'couponType', label: '券类型', type: 'radio', span: 8,
    options: [{ label: '满减券', value: 1 }, { label: '折扣券', value: 2 }],
    rules: [{ required: true, message: '请选择券类型', trigger: 'change' }],
  },
  { field: 'discount', label: '优惠值', type: 'number', span: 8, props: { min: 0.01, precision: 2 }, rules: [{ required: true, message: '请输入优惠值', trigger: 'blur' }] },
  { field: 'minAmount', label: '使用门槛(元)', type: 'number', span: 8, props: { min: 0, precision: 2 } },
  { field: 'maxDiscount', label: '最高抵扣(元, 折扣券)', type: 'number', span: 8, props: { min: 0, precision: 2 }, visible: (m) => m.couponType === 2 },
  { field: 'totalCount', label: '发行量(0=不限)', type: 'number', span: 8, props: { min: 0, precision: 0 } },
  { field: 'perLimit', label: '每人限领', type: 'number', span: 8, props: { min: 1, precision: 0 } },
  {
    field: 'receiveType', label: '领取方式', type: 'select', span: 12,
    options: [{ label: 'C端主动领取', value: 0 }, { label: '仅后台定向发放', value: 1 }],
  },
  {
    field: 'timeType', label: '有效期类型', type: 'select', span: 12,
    options: [{ label: '领取后N天有效', value: 1 }, { label: '固定起止时间', value: 2 }],
  },
  { field: 'days', label: '领取后有效天数', type: 'number', span: 12, props: { min: 1, precision: 0 }, visible: (m) => m.timeType !== 2 },
  { field: 'startAt', label: '生效时间', type: 'datetime', span: 6, props: { valueFormat: 'YYYY-MM-DDTHH:mm:ss' }, visible: (m) => m.timeType === 2 },
  { field: 'endAt', label: '失效时间', type: 'datetime', span: 6, props: { valueFormat: 'YYYY-MM-DDTHH:mm:ss' }, visible: (m) => m.timeType === 2 },
  {
    field: 'scope', label: '使用范围', type: 'select', span: 12,
    options: [{ label: '全场通用', value: 0 }, { label: '指定商品', value: 1 }],
  },
  { field: 'scopeValues', label: '指定商品ID(逗号分隔)', type: 'input', span: 12, visible: (m) => m.scope === 1 },
  { field: 'status', label: '状态', type: 'radio', span: 12, options: [{ label: '启用', value: 1 }, { label: '停用', value: 2 }] },
]

function openEdit(row?: ShopCouponTemplate) {
  Object.keys(form).forEach((k) => delete form[k])
  Object.assign(form, row
    ? { ...row, scopeValues: parseIds(row.scopeValues).join(', ') }
    : { couponType: 1, timeType: 1, days: 30, receiveType: 0, scope: 0, status: 1, totalCount: 0, perLimit: 1 })
  editVisible.value = true
}

function parseIds(json?: string): string[] {
  if (!json) return []
  try { const arr = JSON.parse(json); return Array.isArray(arr) ? arr.map(String) : [] } catch { return [] }
}

async function handleSubmit() {
  const valid = await formRef.value?.validate()
  if (!valid) return
  submitting.value = true
  const command: ShopCouponCommand = {
    name: form.name, tag: form.tag || undefined, descText: form.descText || undefined,
    couponType: form.couponType, discount: Number(form.discount),
    minAmount: form.minAmount != null ? Number(form.minAmount) : undefined,
    maxDiscount: form.maxDiscount != null ? Number(form.maxDiscount) : undefined,
    totalCount: form.totalCount != null ? Number(form.totalCount) : undefined,
    perLimit: form.perLimit != null ? Number(form.perLimit) : undefined,
    receiveType: form.receiveType, timeType: form.timeType,
    days: form.days != null ? Number(form.days) : undefined,
    startAt: form.startAt || undefined, endAt: form.endAt || undefined,
    scope: form.scope,
    scopeValues: form.scope === 1
      ? JSON.stringify(String(form.scopeValues || '').split(/[,，\s]+/).filter(Boolean))
      : undefined,
    status: form.status,
  }
  try {
    if (form.id) await shopAdminApi.updateCoupon(form.id, command)
    else await shopAdminApi.createCoupon(command)
    MateMessage.success(form.id ? '已保存' : '已新增')
    editVisible.value = false
    loadData()
  } catch (e: any) { MateMessage.error(e?.msg || '保存失败') }
  finally { submitting.value = false }
}

async function toggleStatus(row: ShopCouponTemplate) {
  try {
    await shopAdminApi.changeCouponStatus(row.id, row.status === 1 ? 2 : 1)
    MateMessage.success(row.status === 1 ? '已停用' : '已启用')
    loadData()
  } catch (e: any) { MateMessage.error(e?.msg || '操作失败') }
}

async function handleDelete(row: ShopCouponTemplate) {
  try {
    await shopAdminApi.deleteCoupon(row.id)
    MateMessage.success('已删除')
    loadData()
  } catch (e: any) { MateMessage.error(e?.msg || '删除失败') }
}

// ---- 定向发放 ----
const grantVisible = ref(false)
const grantIds = ref('')
const grantTarget = ref<ShopCouponTemplate | null>(null)

function openGrant(row: ShopCouponTemplate) {
  grantTarget.value = row
  grantIds.value = ''
  grantVisible.value = true
}

async function handleGrant() {
  const ids = grantIds.value.split(/[,，\s]+/).filter(Boolean)
  if (!ids.length) { MateMessage.warning('请输入至少一个会员ID'); return }
  submitting.value = true
  try {
    const res = await shopAdminApi.grantCoupon(grantTarget.value!.id, ids)
    MateMessage.success(`发放成功 ${res.data} 张`)
    grantVisible.value = false
    loadData()
  } catch (e: any) { MateMessage.error(e?.msg || '发放失败') }
  finally { submitting.value = false }
}

onMounted(loadData)
</script>

<style scoped>
.sc-discount { color: #f56c6c; font-weight: 600; }
.sc-cond { margin-left: 8px; color: #909399; font-size: 12px; }
.sc-grant-tip { margin-top: 6px; font-size: 12px; color: var(--mc-text-secondary, #909399); }
</style>
