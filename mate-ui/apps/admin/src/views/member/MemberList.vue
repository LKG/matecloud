<template>
  <MatePageCard title="会员管理" description="C 端会员账号、状态与积分/成长值调整">
    <MateSearchBar @search="handleSearch" @reset="handleReset">
      <MateInput v-model="query.keyword" placeholder="昵称 / 手机号 / 用户名 / 编号" clearable style="width: 240px" @enter="handleSearch">
        <template #prefix><Search :size="14" /></template>
      </MateInput>
      <el-select v-model="query.status" placeholder="状态" clearable style="width: 120px">
        <el-option label="正常" :value="1" /><el-option label="冻结" :value="2" /><el-option label="注销" :value="3" />
      </el-select>
      <el-select v-model="query.levelId" placeholder="等级" clearable style="width: 140px">
        <el-option v-for="lv in levels" :key="lv.id" :label="lv.name" :value="lv.id" />
      </el-select>
    </MateSearchBar>

    <MateTable :columns="columns" :data="rows" :loading="loading" row-key="id" :action-width="240" action-label="操作" empty-text="暂无会员">
      <template #col-status="{ row }">
        <MateTag :variant="statusVariant(row.status)" dot>{{ statusLabel(row.status) }}</MateTag>
      </template>
      <template #col-levelName="{ row }">
        <MateTag variant="warning">{{ row.levelName || '—' }}</MateTag>
      </template>
      <template #col-vipExpireAt="{ row }">
        <MateTag v-if="row.isVip === 1" variant="danger" dot>VIP 至 {{ (row.vipExpireAt || '').replace('T', ' ').slice(0, 10) }}</MateTag>
        <span v-else class="mc-vip-none">—</span>
      </template>
      <template #col-requirePwdChange="{ row }">
        <MateTag :variant="row.requirePwdChange === 1 ? 'danger' : 'info'">{{ row.requirePwdChange === 1 ? '待改密' : '—' }}</MateTag>
      </template>
      <template #actions="{ row }">
        <button v-if="row.status === 1" v-permission="'member:member:freeze'" class="mc-action-btn mc-action-btn--danger" @click="handleFreeze(row)">冻结</button>
        <button v-else-if="row.status === 2" v-permission="'member:member:freeze'" class="mc-action-btn" @click="handleUnfreeze(row)">解冻</button>
        <button v-permission="'member:member:points'" class="mc-action-btn" @click="openAdjust(row, 'points')">调整积分</button>
        <button v-permission="'member:member:growth'" class="mc-action-btn" @click="openAdjust(row, 'growth')">调整成长值</button>
        <button v-permission="'member:member:vip'" class="mc-action-btn" @click="openVip(row)">{{ row.isVip === 1 ? '修改VIP' : '开通VIP' }}</button>
        <button v-if="row.requirePwdChange !== 1" v-permission="'member:member:edit'" class="mc-action-btn mc-action-btn--danger" @click="handleRequirePwd(row, true)">要求改密</button>
        <button v-else v-permission="'member:member:edit'" class="mc-action-btn" @click="handleRequirePwd(row, false)">解除改密</button>
      </template>
    </MateTable>

    <MatePagination v-model:page-num="query.pageNum" v-model:page-size="query.pageSize" :total="total" @change="loadData" />

    <MateDialog v-model="adjustVisible" :title="adjustTitle" :submitting="submitting" width="520px" @submit="handleAdjust">
      <MateForm ref="formRef" :schema="adjustSchema" :model-value="form" label-position="top" @update:model-value="(v: any) => Object.assign(form, v)" />
      <div class="mc-adjust-tip">当前{{ adjustMode === 'points' ? '积分' : '成长值' }}：{{ target?.points ?? target?.growth }}（变动值可为负；成长值变动将自动定级）</div>
    </MateDialog>

    <!-- 后台手动开通/延期/清除 VIP(商城套餐支付之外的旁路) -->
    <MateDialog v-model="vipVisible" :title="`VIP 设置 - ${target?.nickname || target?.username || ''}`" :submitting="submitting" width="420px" @submit="handleSetVip">
      <el-form label-position="top">
        <el-form-item label="VIP 到期时间">
          <el-date-picker v-model="vipExpire" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" placeholder="选择到期时间" style="width: 100%" />
        </el-form-item>
      </el-form>
      <div class="mc-adjust-tip">当前到期：{{ target?.vipExpireAt ? target.vipExpireAt.replace('T', ' ').slice(0, 19) : '非 VIP' }}；留空提交即清除 VIP。在线下单支付会自动按套餐天数续期。</div>
    </MateDialog>
  </MatePageCard>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { Search } from 'lucide-vue-next'
import { memberAdminApi, type Member, type MemberLevel } from '@matecloud/core'
import {
  MatePageCard, MateTable, MateInput, MateTag, MateSearchBar, MatePagination,
  MateDialog, MateForm, MateMessage, type MateColumn, type FormSchema,
} from '@matecloud/ui'

defineOptions({ name: 'MemberList' })

const columns: MateColumn[] = [
  { prop: 'nickname', label: '昵称', minWidth: 120 },
  { prop: 'mobile', label: '手机号', width: 130 },
  { prop: 'username', label: '用户名', width: 120 },
  { prop: 'levelName', label: '等级', width: 110 },
  { prop: 'vipExpireAt', label: 'VIP', width: 140 },
  { prop: 'points', label: '积分', width: 90 },
  { prop: 'growth', label: '成长值', width: 90 },
  { prop: 'continuousSignDays', label: '连签', width: 80 },
  { prop: 'requirePwdChange', label: '改密', width: 90 },
  { prop: 'status', label: '状态', width: 100 },
]

const loading = ref(false)
const rows = ref<Member[]>([])
const total = ref(0)
const levels = ref<MemberLevel[]>([])
const query = reactive<{ keyword: string; status?: number; levelId?: string; pageNum: number; pageSize: number }>({ keyword: '', status: undefined, levelId: undefined, pageNum: 1, pageSize: 20 })

function statusLabel(s: number) { return s === 1 ? '正常' : s === 2 ? '冻结' : '注销' }
function statusVariant(s: number) { return s === 1 ? 'success' : s === 2 ? 'danger' : 'info' }

async function loadData() {
  loading.value = true
  try {
    const res = await memberAdminApi.pageMembers({ ...query })
    rows.value = res.data.list
    total.value = res.data.total
  } catch (e: any) { MateMessage.error(e?.msg || '加载失败') }
  finally { loading.value = false }
}
async function loadLevels() {
  try { const res = await memberAdminApi.listLevels(); levels.value = res.data } catch { /* ignore */ }
}
function handleSearch() { query.pageNum = 1; loadData() }
function handleReset() { query.keyword = ''; query.status = undefined; query.levelId = undefined; handleSearch() }

async function handleFreeze(row: Member) {
  try { await memberAdminApi.freeze(row.id); MateMessage.success('已冻结'); loadData() }
  catch (e: any) { MateMessage.error(e?.msg || '操作失败') }
}
async function handleUnfreeze(row: Member) {
  try { await memberAdminApi.unfreeze(row.id); MateMessage.success('已解冻'); loadData() }
  catch (e: any) { MateMessage.error(e?.msg || '操作失败') }
}

/** 沉睡导入账号加固: 标记/解除"下次登录强制改密"。 */
async function handleRequirePwd(row: Member, required: boolean) {
  try {
    await memberAdminApi.setRequirePwdChange(row.id, required)
    MateMessage.success(required ? '已标记: 该账号下次登录将强制改密' : '已解除强制改密标记')
    loadData()
  } catch (e: any) { MateMessage.error(e?.msg || '操作失败') }
}

const adjustVisible = ref(false)
const submitting = ref(false)
const formRef = ref<InstanceType<typeof MateForm>>()
const form = reactive<Record<string, any>>({})
const target = ref<Member | null>(null)
const adjustMode = ref<'points' | 'growth'>('points')
const adjustTitle = computed(() => adjustMode.value === 'points' ? '调整积分' : '调整成长值')
const adjustSchema = computed<FormSchema[]>(() => [
  { field: 'delta', label: '变动值', type: 'number', span: 24, props: { precision: 0 }, rules: [{ required: true, message: '请输入变动值', trigger: 'blur' }] },
  { field: 'remark', label: '备注', type: 'input', span: 24 },
])

function openAdjust(row: Member, mode: 'points' | 'growth') {
  target.value = row
  adjustMode.value = mode
  Object.keys(form).forEach((k) => delete form[k])
  Object.assign(form, { delta: 0, remark: '' })
  adjustVisible.value = true
}

async function handleAdjust() {
  const valid = await formRef.value?.validate()
  if (!valid || !target.value) return
  const delta = Number(form.delta)
  if (!delta) { MateMessage.warning('变动值不能为 0'); return }
  submitting.value = true
  try {
    if (adjustMode.value === 'points') await memberAdminApi.adjustPoints(target.value.id, delta, form.remark)
    else await memberAdminApi.adjustGrowth(target.value.id, delta, form.remark)
    MateMessage.success('调整成功')
    adjustVisible.value = false
    loadData()
  } catch (e: any) { MateMessage.error(e?.msg || '调整失败') }
  finally { submitting.value = false }
}

// ---- VIP 设置 ----
const vipVisible = ref(false)
const vipExpire = ref('')
function openVip(row: Member) {
  target.value = row
  vipExpire.value = row.vipExpireAt || ''
  vipVisible.value = true
}
async function handleSetVip() {
  if (!target.value) return
  submitting.value = true
  try {
    await memberAdminApi.setVipExpire(target.value.id, vipExpire.value || undefined)
    MateMessage.success(vipExpire.value ? 'VIP 已设置' : 'VIP 已清除')
    vipVisible.value = false
    loadData()
  } catch (e: any) { MateMessage.error(e?.msg || '操作失败') }
  finally { submitting.value = false }
}

onMounted(() => { loadLevels(); loadData() })
</script>

<style scoped>
.mc-adjust-tip { margin-top: 8px; font-size: 12px; color: var(--mc-text-secondary, #909399); }
.mc-vip-none { color: var(--mc-text-secondary, #c0c4cc); }
</style>
