<template>
  <MatePageCard title="首页导航" description="会员端新首页导航宫格, 按分组卡片展示; 停用后 C 端不再展示">
    <MateSearchBar @search="loadData" @reset="loadData">
      <span class="cn-total">共 {{ rows.length }} 条</span>
      <el-button type="primary" v-permission="'cms:nav:add'" @click="openEdit()">
        <Plus :size="14" style="margin-right: 4px" />新增导航
      </el-button>
    </MateSearchBar>

    <MateTable :columns="columns" :data="rows" :loading="loading" row-key="id" :action-width="140" action-label="操作" empty-text="暂无导航">
      <template #col-icon="{ row }">
        <img v-if="isImg(row.icon)" :src="row.icon!" class="cn-icon-img" alt="" />
        <span v-else class="cn-icon">{{ row.icon || '—' }}</span>
      </template>
      <template #col-external="{ row }">
        <MateTag :variant="row.external === 1 ? 'warning' : 'primary'">{{ row.external === 1 ? '外链' : '内部' }}</MateTag>
      </template>
      <template #col-groupName="{ row }">
        <MateTag v-if="row.groupName" variant="info">{{ row.groupName }}</MateTag>
        <span v-else>—</span>
      </template>
      <template #col-status="{ row }">
        <MateTag :variant="row.status === 1 ? 'success' : 'info'" dot>{{ row.status === 1 ? '启用' : '停用' }}</MateTag>
      </template>
      <template #actions="{ row }">
        <button v-permission="'cms:nav:edit'" class="mc-action-btn" @click="openEdit(row)">编辑</button>
        <button v-permission="'cms:nav:delete'" class="mc-action-btn mc-action-btn--danger" @click="handleDelete(row)">删除</button>
      </template>
    </MateTable>

    <MateDialog v-model="editVisible" :title="form.id ? '编辑导航' : '新增导航'" :submitting="submitting" width="600px" @submit="handleSubmit">
      <MateForm ref="formRef" :schema="schema" :model-value="form" label-position="top" @update:model-value="(v: any) => Object.assign(form, v)" />
    </MateDialog>
  </MatePageCard>
</template>

<script setup lang="ts">
import { reactive, ref, computed, onMounted } from 'vue'
import { Plus } from 'lucide-vue-next'
import { cmsAdminApi, type CmsNav, type CmsNavCommand } from '@matecloud/core'
import {
  MatePageCard, MateTable, MateTag, MateSearchBar, MateDialog, MateForm, MateMessage,
  type MateColumn, type FormSchema,
} from '@matecloud/ui'

defineOptions({ name: 'NavList' })

function isImg(icon?: string | null): boolean {
  return !!icon && /^(https?:)?\/\//.test(icon)
}

const columns: MateColumn[] = [
  { prop: 'icon', label: '图标', width: 72 },
  { prop: 'name', label: '名称', minWidth: 120 },
  { prop: 'groupName', label: '分组', width: 110 },
  { prop: 'url', label: '地址', minWidth: 160 },
  { prop: 'external', label: '类型', width: 90 },
  { prop: 'sort', label: '排序', width: 80 },
  { prop: 'status', label: '状态', width: 90 },
]

const schema = computed<FormSchema[]>(() => [
  { field: 'name', label: '导航名称', type: 'input', span: 12, rules: [{ required: true, message: '请输入名称', trigger: 'blur' }] },
  { field: 'icon', label: '图标(emoji 或图片URL)', type: 'input', span: 12, placeholder: '如 🛍️ 或 https://...' },
  { field: 'url', label: '跳转地址', type: 'input', span: 24, rules: [{ required: true, message: '请输入地址', trigger: 'blur' }], placeholder: '内部路由如 /shop; 外链如 https://...' },
  { field: 'description', label: '描述', type: 'input', span: 24 },
  { field: 'groupName', label: '分组卡片名', type: 'input', span: 12, placeholder: '如 常用功能' },
  {
    field: 'external', label: '链接类型', type: 'select', span: 12,
    options: [{ label: '内部路由', value: 0 }, { label: '外部链接', value: 1 }],
  },
  { field: 'sort', label: '排序', type: 'number', span: 12, props: { min: 0, precision: 0 } },
  { field: 'status', label: '状态', type: 'radio', span: 12, options: [{ label: '启用', value: 1 }, { label: '停用', value: 0 }] },
])

const loading = ref(false)
const rows = ref<CmsNav[]>([])
async function loadData() {
  loading.value = true
  try { rows.value = (await cmsAdminApi.listNavs()).data || [] }
  catch (e: any) { MateMessage.error(e?.msg || '加载失败') }
  finally { loading.value = false }
}

const editVisible = ref(false)
const submitting = ref(false)
const formRef = ref<InstanceType<typeof MateForm>>()
const form = reactive<Record<string, any>>({})
function openEdit(row?: CmsNav) {
  Object.keys(form).forEach((k) => delete form[k])
  Object.assign(form, row ? { ...row } : { external: 0, status: 1, sort: 0 })
  editVisible.value = true
}

async function handleSubmit() {
  const valid = await formRef.value?.validate()
  if (!valid) return
  submitting.value = true
  const command: CmsNavCommand = {
    name: form.name, icon: form.icon || undefined, url: form.url,
    description: form.description || undefined, groupName: form.groupName || undefined,
    external: form.external, sort: form.sort != null ? Number(form.sort) : undefined, status: form.status,
  }
  try {
    if (form.id) await cmsAdminApi.updateNav(form.id, command)
    else await cmsAdminApi.createNav(command)
    MateMessage.success(form.id ? '已保存' : '已新增')
    editVisible.value = false
    loadData()
  } catch (e: any) { MateMessage.error(e?.msg || '保存失败') }
  finally { submitting.value = false }
}

async function handleDelete(row: CmsNav) {
  try {
    await cmsAdminApi.deleteNav(row.id)
    MateMessage.success('已删除')
    loadData()
  } catch (e: any) { MateMessage.error(e?.msg || '删除失败') }
}

onMounted(loadData)
</script>

<style scoped>
.cn-total { color: #909399; font-size: 13px; margin-right: auto; }
.cn-icon { font-size: 20px; }
.cn-icon-img { width: 24px; height: 24px; border-radius: 4px; object-fit: cover; display: block; }
</style>
