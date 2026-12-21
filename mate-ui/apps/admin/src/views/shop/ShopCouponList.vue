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
      <template #col-scopeText="{ row }">
        <MateTag :variant="row.scope === 0 || row.scope == null ? 'info' : 'primary'">{{ scopeLabel(row) }}</MateTag>
      </template>
      <template #col-userScope="{ row }">
        <MateTag v-if="row.userScope === 1" variant="success">仅新用户</MateTag>
        <MateTag v-else-if="row.userScope === 2" variant="warning">仅老用户</MateTag>
        <span v-else class="sc-cond">新老同享</span>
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
      <MateForm ref="formRef" :schema="schema" :model-value="form" label-position="top" @update:model-value="(v: any) => Object.assign(form, v)">
        <!-- 范围取值: scope=1 手输商品ID / scope=2 品类多选(候选来自商品库, 可直接输入新品类) -->
        <template #field-scopeExtra>
          <el-input v-if="form.scope === 1" v-model="form.scopeIds" placeholder="指定商品ID, 逗号分隔" />
          <el-select v-else-if="form.scope === 2" v-model="scopeCats" multiple filterable allow-create default-first-option
            placeholder="选择或输入品类" style="width: 100%">
            <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
          </el-select>
        </template>
      </MateForm>
      <div class="sc-grant-tip">新老用户口径: 是否已有已支付订单; 仅领取时校验, 后台定向发放不拦截。</div>
    </MateDialog>

    <!-- 定向发放: 从会员列表勾选, 不再手输 ID -->
    <MateDialog v-model="grantVisible" :title="`定向发券 - ${grantTarget?.name || ''}`" :submitting="submitting" width="640px" @submit="handleGrant">
      <div class="sc-grant-tools">
        <MateInput v-model="memberQuery.keyword" placeholder="昵称/手机号/账号" clearable style="width: 240px" @enter="searchMembers">
          <template #prefix><Search :size="14" /></template>
        </MateInput>
        <el-button @click="searchMembers">查询</el-button>
        <span class="sc-grant-count">已选 {{ selectedMembers.length }} 人</span>
        <el-button v-if="selectedMembers.length" link type="danger" @click="selectedMembers = []">清空</el-button>
      </div>

      <div v-loading="memberLoading" class="sc-member-list">
        <div v-for="m in members" :key="m.id" class="sc-member-row" :class="{ 'is-picked': isPicked(m.id) }" @click="toggleMember(m)">
          <el-checkbox :model-value="isPicked(m.id)" @click.stop @change="toggleMember(m)" />
          <div class="sc-member-main">
            <span class="sc-member-name">{{ m.nickname || m.username || '未命名' }}</span>
            <span class="sc-member-mobile">{{ m.mobile }}</span>
          </div>
          <div class="sc-member-meta">
            <MateTag v-if="m.vipExpireAt && m.vipExpireAt > nowIso" variant="warning" size="sm">VIP</MateTag>
            <MateTag :variant="m.status === 1 ? 'success' : 'danger'" size="sm">{{ m.status === 1 ? '正常' : '冻结' }}</MateTag>
          </div>
        </div>
        <div v-if="!memberLoading && !members.length" class="sc-member-empty">无匹配会员</div>
      </div>
      <el-pagination
        v-model:current-page="memberQuery.pageNum" v-model:page-size="memberQuery.pageSize"
        :total="memberTotal" layout="total, prev, pager, next" small background
        style="margin-top: 8px; justify-content: flex-end" @current-change="loadMembers" />
      <div class="sc-grant-tip">发放的券实例来源标记为后台发放, 立即生效并按券模板规则计算到期时间; 不受新老用户限制。</div>
    </MateDialog>
  </MatePageCard>
</template>

<script setup lang="ts">
import { reactive, ref, computed, onMounted } from 'vue'
import { Search, Plus } from 'lucide-vue-next'
import { memberAdminApi, shopAdminApi, type Member, type ShopCouponTemplate, type ShopCouponCommand } from '@matecloud/core'
import {
  MatePageCard, MateTable, MateInput, MateTag, MateSearchBar,
  MateDialog, MateForm, MateMessage, type MateColumn, type FormSchema,
} from '@matecloud/ui'

defineOptions({ name: 'ShopCouponList' })

const columns: MateColumn[] = [
  { prop: 'name', label: '券名称', minWidth: 140 },
  { prop: 'couponType', label: '类型', width: 88 },
  { prop: 'discount', label: '优惠力度', minWidth: 150 },
  { prop: 'scopeText', label: '使用范围', width: 110 },
  { prop: 'userScope', label: '适用人群', width: 96 },
  { prop: 'received', label: '领取/发行', width: 100 },
  { prop: 'validity', label: '有效期', minWidth: 170 },
  { prop: 'status', label: '状态', width: 78 },
]

function fmt(v?: string) { return v ? String(v).replace('T', ' ').slice(0, 16) : '-' }
function parseIds(json?: string): string[] {
  if (!json) return []
  try { const arr = JSON.parse(json); return Array.isArray(arr) ? arr.map(String) : [] } catch { return [] }
}
function scopeLabel(row: ShopCouponTemplate) {
  if (row.scope === 1) return `指定${parseIds(row.scopeValues).length}个商品`
  if (row.scope === 2) return `品类: ${parseIds(row.scopeValues).join('/') || '-'}`
  return '全场通用'
}

const loading = ref(false)
const rows = ref<ShopCouponTemplate[]>([])
const query = reactive<{ keyword: string }>({ keyword: '' })
const categories = ref<string[]>([])

async function loadData() {
  loading.value = true
  try {
    const res = await shopAdminApi.listCoupons(query.keyword || undefined)
    rows.value = res.data
  } catch (e: any) { MateMessage.error(e?.msg || '加载失败') }
  finally { loading.value = false }
}
async function loadCategories() {
  try { categories.value = (await shopAdminApi.listCategories()).data || [] } catch { /* 候选失败不阻塞 */ }
}

// ---- 新增/编辑 ----
const editVisible = ref(false)
const submitting = ref(false)
const formRef = ref<InstanceType<typeof MateForm>>()
const form = reactive<Record<string, any>>({})
const scopeCats = ref<string[]>([])
const schema = computed<FormSchema[]>(() => [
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
    field: 'userScope', label: '适用人群', type: 'select', span: 12,
    options: [{ label: '新老用户同享', value: 0 }, { label: '仅新用户', value: 1 }, { label: '仅老用户', value: 2 }],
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
    options: [{ label: '全场通用', value: 0 }, { label: '指定商品', value: 1 }, { label: '指定品类', value: 2 }],
  },
  { field: 'scopeExtra', label: '范围取值', type: 'custom', span: 12, visible: (m) => m.scope === 1 || m.scope === 2 },
  { field: 'status', label: '状态', type: 'radio', span: 12, options: [{ label: '启用', value: 1 }, { label: '停用', value: 2 }] },
])

function openEdit(row?: ShopCouponTemplate) {
  Object.keys(form).forEach((k) => delete form[k])
  const vals = row ? parseIds(row.scopeValues) : []
  Object.assign(form, row
    ? { ...row, scopeIds: row.scope === 1 ? vals.join(', ') : undefined }
    : { couponType: 1, timeType: 1, days: 30, receiveType: 0, userScope: 0, scope: 0, status: 1, totalCount: 0, perLimit: 1 })
  scopeCats.value = row?.scope === 2 ? vals : []
  editVisible.value = true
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
    userScope: form.userScope ?? 0,
    days: form.days != null ? Number(form.days) : undefined,
    startAt: form.startAt || undefined, endAt: form.endAt || undefined,
    scope: form.scope,
    scopeValues: form.scope === 1
      ? JSON.stringify(String(form.scopeIds || '').split(/[,，\s]+/).filter(Boolean))
      : form.scope === 2 ? JSON.stringify(scopeCats.value) : undefined,
    status: form.status,
  }
  if (form.scope === 2 && !scopeCats.value.length) { MateMessage.warning('请选择至少一个品类'); submitting.value = false; return }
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

// ---- 定向发放(会员列表选定) ----
const grantVisible = ref(false)
const grantTarget = ref<ShopCouponTemplate | null>(null)
const memberLoading = ref(false)
const members = ref<Member[]>([])
const memberTotal = ref(0)
const selectedMembers = ref<Member[]>([])
const memberQuery = reactive<{ keyword: string; pageNum: number; pageSize: number }>({ keyword: '', pageNum: 1, pageSize: 10 })
const nowIso = new Date().toISOString()

function isPicked(id: string) { return selectedMembers.value.some((m) => m.id === id) }
function toggleMember(m: Member) {
  const i = selectedMembers.value.findIndex((x) => x.id === m.id)
  if (i >= 0) selectedMembers.value.splice(i, 1)
  else selectedMembers.value.push(m)
}

async function loadMembers() {
  memberLoading.value = true
  try {
    const res = await memberAdminApi.pageMembers({ ...memberQuery, status: 1 })
    members.value = res.data.list
    memberTotal.value = res.data.total
  } catch (e: any) { MateMessage.error(e?.msg || '会员加载失败') }
  finally { memberLoading.value = false }
}
function searchMembers() { memberQuery.pageNum = 1; loadMembers() }

function openGrant(row: ShopCouponTemplate) {
  grantTarget.value = row
  selectedMembers.value = []
  memberQuery.keyword = ''
  memberQuery.pageNum = 1
  grantVisible.value = true
  loadMembers()
}

async function handleGrant() {
  if (!selectedMembers.value.length) { MateMessage.warning('请勾选至少一位会员'); return }
  submitting.value = true
  try {
    const res = await shopAdminApi.grantCoupon(grantTarget.value!.id, selectedMembers.value.map((m) => m.id))
    MateMessage.success(`发放成功 ${res.data} 张`)
    grantVisible.value = false
    loadData()
  } catch (e: any) { MateMessage.error(e?.msg || '发放失败') }
  finally { submitting.value = false }
}

onMounted(() => { loadData(); loadCategories() })
</script>

<style scoped>
.sc-discount { color: #f56c6c; font-weight: 600; }
.sc-cond { margin-left: 8px; color: #909399; font-size: 12px; }
.sc-grant-tip { margin-top: 6px; font-size: 12px; color: var(--mc-text-secondary, #909399); }
.sc-grant-tools { display: flex; align-items: center; gap: 8px; margin-bottom: 8px; }
.sc-grant-count { margin-left: auto; font-size: 12px; color: #909399; }
.sc-member-list { border: 1px solid var(--el-border-color-lighter, #ebeef5); border-radius: 8px; max-height: 320px; overflow-y: auto; }
.sc-member-row { display: flex; align-items: center; gap: 10px; padding: 8px 12px; cursor: pointer; border-bottom: 1px solid var(--el-border-color-lighter, #f2f6fc); }
.sc-member-row:last-child { border-bottom: none; }
.sc-member-row:hover { background: var(--el-fill-color-light, #f5f7fa); }
.sc-member-row.is-picked { background: var(--el-color-primary-light-9, #ecf5ff); }
.sc-member-main { flex: 1; display: flex; flex-direction: column; min-width: 0; }
.sc-member-name { font-size: 13px; font-weight: 500; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.sc-member-mobile { font-size: 12px; color: #909399; }
.sc-member-meta { display: flex; gap: 4px; }
.sc-member-empty { padding: 24px; text-align: center; font-size: 12px; color: #909399; }
</style>
