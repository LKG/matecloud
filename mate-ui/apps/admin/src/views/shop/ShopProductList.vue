<template>
  <MatePageCard title="商城商品" description="会员套餐 / 虚拟商品 / 实物商品(预留)的上下架与权益配置">
    <MateSearchBar @search="handleSearch" @reset="handleReset">
      <MateInput v-model="query.keyword" placeholder="商品名称" clearable style="width: 220px" @enter="handleSearch">
        <template #prefix><Search :size="14" /></template>
      </MateInput>
      <el-select v-model="query.type" placeholder="类型" clearable style="width: 130px">
        <el-option label="会员套餐" :value="1" /><el-option label="虚拟商品" :value="2" /><el-option label="实物商品" :value="3" />
      </el-select>
      <el-select v-model="query.status" placeholder="状态" clearable style="width: 110px">
        <el-option label="上架" :value="1" /><el-option label="下架" :value="2" />
      </el-select>
      <el-button type="primary" v-permission="'shop:product:add'" @click="openEdit()">
        <Plus :size="14" style="margin-right: 4px" />新增商品
      </el-button>
    </MateSearchBar>

    <MateTable :columns="columns" :data="rows" :loading="loading" row-key="id" :action-width="200" action-label="操作" empty-text="暂无商品">
      <template #col-type="{ row }">
        <MateTag :variant="row.type === 1 ? 'warning' : row.type === 2 ? 'primary' : 'info'">{{ typeLabel(row.type) }}</MateTag>
      </template>
      <template #col-price="{ row }">
        <span class="sp-price">¥{{ row.price }}</span>
        <s v-if="row.originalPrice" class="sp-origin">¥{{ row.originalPrice }}</s>
      </template>
      <template #col-benefits="{ row }">
        <MateTag v-for="b in parseBenefits(row.benefits)" :key="b" variant="success" class="sp-benefit">{{ b }}</MateTag>
        <span v-if="!parseBenefits(row.benefits).length">—</span>
      </template>
      <template #col-status="{ row }">
        <MateTag :variant="row.status === 1 ? 'success' : 'info'" dot>{{ row.status === 1 ? '上架' : '下架' }}</MateTag>
      </template>
      <template #actions="{ row }">
        <button v-permission="'shop:product:edit'" class="mc-action-btn" @click="openEdit(row)">编辑</button>
        <button v-permission="'shop:product:edit'" class="mc-action-btn" @click="toggleStatus(row)">{{ row.status === 1 ? '下架' : '上架' }}</button>
        <button v-permission="'shop:product:delete'" class="mc-action-btn mc-action-btn--danger" @click="handleDelete(row)">删除</button>
      </template>
    </MateTable>

    <MatePagination v-model:page-num="query.pageNum" v-model:page-size="query.pageSize" :total="total" @change="loadData" />

    <MateDialog v-model="editVisible" :title="form.id ? '编辑商品' : '新增商品'" :submitting="submitting" width="640px" @submit="handleSubmit">
      <MateForm ref="formRef" :schema="schema" :model-value="form" label-position="top" @update:model-value="(v: any) => Object.assign(form, v)" />
    </MateDialog>
  </MatePageCard>
</template>

<script setup lang="ts">
import { reactive, ref, onMounted } from 'vue'
import { Search, Plus } from 'lucide-vue-next'
import { shopAdminApi, type ShopProduct, type ShopProductCommand } from '@matecloud/core'
import {
  MatePageCard, MateTable, MateInput, MateTag, MateSearchBar, MatePagination,
  MateDialog, MateForm, MateMessage, type MateColumn, type FormSchema,
} from '@matecloud/ui'

defineOptions({ name: 'ShopProductList' })

const columns: MateColumn[] = [
  { prop: 'name', label: '商品名称', minWidth: 160 },
  { prop: 'type', label: '类型', width: 100 },
  { prop: 'price', label: '价格', width: 130 },
  { prop: 'durationDays', label: '会员天数', width: 90 },
  { prop: 'pointsGift', label: '赠送积分', width: 90 },
  { prop: 'benefits', label: '权益标签', minWidth: 180 },
  { prop: 'sales', label: '销量', width: 80 },
  { prop: 'sort', label: '排序', width: 70 },
  { prop: 'status', label: '状态', width: 90 },
]

function typeLabel(t: number) { return t === 1 ? '会员套餐' : t === 2 ? '虚拟商品' : '实物商品' }
function parseBenefits(json?: string): string[] {
  if (!json) return []
  try { const arr = JSON.parse(json); return Array.isArray(arr) ? arr.map(String) : [] } catch { return [] }
}

const loading = ref(false)
const rows = ref<ShopProduct[]>([])
const total = ref(0)
const query = reactive<{ keyword: string; type?: number; status?: number; pageNum: number; pageSize: number }>({ keyword: '', type: undefined, status: undefined, pageNum: 1, pageSize: 20 })

async function loadData() {
  loading.value = true
  try {
    const res = await shopAdminApi.pageProducts({ ...query })
    rows.value = res.data.list
    total.value = res.data.total
  } catch (e: any) { MateMessage.error(e?.msg || '加载失败') }
  finally { loading.value = false }
}
function handleSearch() { query.pageNum = 1; loadData() }
function handleReset() { query.keyword = ''; query.type = undefined; query.status = undefined; handleSearch() }

// ---- 新增/编辑 ----
const editVisible = ref(false)
const submitting = ref(false)
const formRef = ref<InstanceType<typeof MateForm>>()
const form = reactive<Record<string, any>>({})
const schema: FormSchema[] = [
  { field: 'name', label: '商品名称', type: 'input', span: 12, rules: [{ required: true, message: '请输入商品名称', trigger: 'blur' }] },
  { field: 'subtitle', label: '副标题', type: 'input', span: 12 },
  {
    field: 'type', label: '商品类型', type: 'select', span: 8,
    options: [{ label: '会员套餐', value: 1 }, { label: '虚拟商品', value: 2 }, { label: '实物商品', value: 3 }],
    rules: [{ required: true, message: '请选择类型', trigger: 'change' }],
  },
  { field: 'price', label: '售价(元)', type: 'number', span: 8, props: { min: 0, precision: 2 }, rules: [{ required: true, message: '请输入售价', trigger: 'blur' }] },
  { field: 'originalPrice', label: '划线价(元)', type: 'number', span: 8, props: { min: 0, precision: 2 } },
  { field: 'durationDays', label: '会员天数', type: 'number', span: 8, props: { min: 0, precision: 0 }, visible: (m) => m.type === 1 },
  { field: 'pointsGift', label: '赠送积分', type: 'number', span: 8, props: { min: 0, precision: 0 } },
  { field: 'sort', label: '排序', type: 'number', span: 8, props: { min: 0, precision: 0 } },
  { field: 'tag', label: '角标文案', type: 'input', span: 12, placeholder: '如: 超值特惠' },
  { field: 'benefitsText', label: '权益标签(逗号分隔)', type: 'input', span: 12, placeholder: '如: 享文档+AI权益, 专属客服' },
  { field: 'coverUrl', label: '封面图 URL', type: 'input', span: 24 },
  { field: 'detail', label: '图文详情', type: 'textarea', span: 24, props: { rows: 3 } },
  { field: 'status', label: '上架状态', type: 'radio', span: 12, options: [{ label: '上架', value: 1 }, { label: '下架', value: 2 }] },
  { field: 'remark', label: '备注', type: 'input', span: 12 },
]

function openEdit(row?: ShopProduct) {
  Object.keys(form).forEach((k) => delete form[k])
  Object.assign(form, row
    ? { ...row, benefitsText: parseBenefits(row.benefits).join(', ') }
    : { type: 1, status: 1, sort: 0, price: undefined, pointsGift: 0, durationDays: 365 })
  editVisible.value = true
}

async function handleSubmit() {
  const valid = await formRef.value?.validate()
  if (!valid) return
  submitting.value = true
  const benefits = String(form.benefitsText || '')
    .split(/[,，]/).map((s) => s.trim()).filter(Boolean)
  const command: ShopProductCommand = {
    name: form.name, subtitle: form.subtitle || undefined, type: form.type,
    price: Number(form.price), originalPrice: form.originalPrice != null ? Number(form.originalPrice) : undefined,
    durationDays: form.durationDays != null ? Number(form.durationDays) : undefined,
    pointsGift: form.pointsGift != null ? Number(form.pointsGift) : undefined,
    tag: form.tag || undefined, benefits: JSON.stringify(benefits),
    coverUrl: form.coverUrl || undefined, detail: form.detail || undefined,
    status: form.status, sort: form.sort != null ? Number(form.sort) : undefined, remark: form.remark || undefined,
  }
  try {
    if (form.id) await shopAdminApi.updateProduct(form.id, command)
    else await shopAdminApi.createProduct(command)
    MateMessage.success(form.id ? '已保存' : '已新增')
    editVisible.value = false
    loadData()
  } catch (e: any) { MateMessage.error(e?.msg || '保存失败') }
  finally { submitting.value = false }
}

async function toggleStatus(row: ShopProduct) {
  try {
    await shopAdminApi.changeProductStatus(row.id, row.status === 1 ? 2 : 1)
    MateMessage.success(row.status === 1 ? '已下架' : '已上架')
    loadData()
  } catch (e: any) { MateMessage.error(e?.msg || '操作失败') }
}

async function handleDelete(row: ShopProduct) {
  try {
    await shopAdminApi.deleteProduct(row.id)
    MateMessage.success('已删除')
    loadData()
  } catch (e: any) { MateMessage.error(e?.msg || '删除失败') }
}

onMounted(loadData)
</script>

<style scoped>
.sp-price { color: #e6a23c; font-weight: 600; }
.sp-origin { margin-left: 6px; color: #b3b3b3; font-size: 12px; }
.sp-benefit { margin: 0 4px 2px 0; }
</style>
