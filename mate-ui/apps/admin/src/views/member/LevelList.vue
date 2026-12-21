<template>
  <MatePageCard title="等级配置" description="会员成长值等级、阈值与权益（按成长值自动定级，只升不降）">
    <template #actions>
      <MateButton v-permission="'member:level:add'" variant="primary" @click="openDialog()">
        <template #icon><Plus :size="14" /></template>新建等级
      </MateButton>
    </template>

    <MateTable :columns="columns" :data="rows" :loading="loading" row-key="id" :action-width="160" action-label="操作" empty-text="暂无等级">
      <template #col-isDefault="{ row }">
        <MateTag v-if="row.isDefault === 1" variant="success">默认</MateTag>
        <span v-else>—</span>
      </template>
      <template #col-discountRate="{ row }">{{ row.discountRate }} 折</template>
      <template #col-pointsEarnRate="{ row }">{{ row.pointsEarnRate }}×</template>
      <template #actions="{ row }">
        <button v-permission="'member:level:edit'" class="mc-action-btn" @click="openDialog(row)">编辑</button>
        <MateInlineConfirm title="确认删除该等级?" @confirm="handleDelete(row)">
          <button v-permission="'member:level:delete'" class="mc-action-btn mc-action-btn--danger">删除</button>
        </MateInlineConfirm>
      </template>
    </MateTable>

    <MateDialog v-model="dialogVisible" :title="editing ? '编辑等级' : '新建等级'" :submitting="submitting" width="640px" @submit="handleSubmit">
      <MateForm ref="formRef" :schema="formSchema" :model-value="form" label-position="top" @update:model-value="(v: any) => Object.assign(form, v)" />
    </MateDialog>
  </MatePageCard>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { Plus } from 'lucide-vue-next'
import { memberAdminApi, type MemberLevel, type MemberLevelCommand } from '@matecloud/core'
import {
  MatePageCard, MateTable, MateButton, MateTag, MateDialog, MateForm, MateMessage,
  MateInlineConfirm, type MateColumn, type FormSchema,
} from '@matecloud/ui'

defineOptions({ name: 'MemberLevelList' })

const columns: MateColumn[] = [
  { prop: 'levelNo', label: '序号', width: 80 },
  { prop: 'name', label: '等级名称', minWidth: 140 },
  { prop: 'growthThreshold', label: '成长值门槛', width: 120 },
  { prop: 'discountRate', label: '折扣', width: 100 },
  { prop: 'pointsEarnRate', label: '积分倍率', width: 100 },
  { prop: 'isDefault', label: '默认', width: 90 },
]

const loading = ref(false)
const rows = ref<MemberLevel[]>([])

async function loadData() {
  loading.value = true
  try { const res = await memberAdminApi.listLevels(); rows.value = res.data }
  catch (e: any) { MateMessage.error(e?.msg || '加载失败') }
  finally { loading.value = false }
}

async function handleDelete(row: MemberLevel) {
  try { await memberAdminApi.deleteLevel(row.id); MateMessage.success('删除成功'); loadData() }
  catch (e: any) { MateMessage.error(e?.msg || '删除失败') }
}

const dialogVisible = ref(false)
const editing = ref<MemberLevel | null>(null)
const submitting = ref(false)
const formRef = ref<InstanceType<typeof MateForm>>()
const form = reactive<Record<string, any>>({})

const formSchema = computed<FormSchema[]>(() => [
  { field: 'name', label: '等级名称', type: 'input', span: 24, rules: [{ required: true, message: '请输入等级名称', trigger: 'blur' }] },
  { field: 'levelNo', label: '等级序号', type: 'number', span: 8, props: { min: 1, precision: 0 }, rules: [{ required: true, message: '请输入序号', trigger: 'blur' }] },
  { field: 'growthThreshold', label: '成长值门槛', type: 'number', span: 8, props: { min: 0, precision: 0 }, rules: [{ required: true, message: '请输入门槛', trigger: 'blur' }] },
  { field: 'isDefault', label: '默认等级', type: 'select', span: 8, props: { options: [{ label: '否', value: 0 }, { label: '是', value: 1 }] } },
  { field: 'discountRate', label: '折扣率(10=无折扣)', type: 'number', span: 12, props: { min: 0, max: 10, precision: 2, step: 0.1 } },
  { field: 'pointsEarnRate', label: '积分倍率', type: 'number', span: 12, props: { min: 0, precision: 2, step: 0.1 } },
  { field: 'privileges', label: '权益清单(JSON)', type: 'textarea', span: 24 },
])

function openDialog(row?: MemberLevel) {
  editing.value = row || null
  Object.keys(form).forEach((k) => delete form[k])
  Object.assign(form, {
    name: row?.name || '', levelNo: row?.levelNo ?? (rows.value.length + 1), growthThreshold: row?.growthThreshold ?? 0,
    discountRate: row?.discountRate ?? 10, pointsEarnRate: row?.pointsEarnRate ?? 1,
    privileges: row?.privileges || '', isDefault: row?.isDefault ?? 0,
  })
  dialogVisible.value = true
}

async function handleSubmit() {
  const valid = await formRef.value?.validate()
  if (!valid) return
  submitting.value = true
  try {
    const payload = { ...form } as MemberLevelCommand
    if (editing.value) await memberAdminApi.updateLevel(editing.value.id, payload)
    else await memberAdminApi.createLevel(payload)
    MateMessage.success('保存成功')
    dialogVisible.value = false
    loadData()
  } catch (e: any) { MateMessage.error(e?.msg || '保存失败') }
  finally { submitting.value = false }
}

onMounted(loadData)
</script>
