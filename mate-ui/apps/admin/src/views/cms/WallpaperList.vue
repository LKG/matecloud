<template>
  <MatePageCard title="首页壁纸" description="会员端新首页可选壁纸背景, 停用后 C 端不再展示">
    <MateSearchBar @search="loadData" @reset="loadData">
      <span class="cw-total">共 {{ rows.length }} 张</span>
      <el-button type="primary" v-permission="'cms:wallpaper:add'" @click="openEdit()">
        <Plus :size="14" style="margin-right: 4px" />新增壁纸
      </el-button>
    </MateSearchBar>

    <MateTable :columns="columns" :data="rows" :loading="loading" row-key="id" :action-width="140" action-label="操作" empty-text="暂无壁纸">
      <template #col-url="{ row }">
        <img v-if="row.url" :src="row.url" class="cw-thumb" alt="" />
        <span v-else>—</span>
      </template>
      <template #col-category="{ row }">
        <MateTag v-if="row.category" variant="info">{{ row.category }}</MateTag>
        <span v-else>—</span>
      </template>
      <template #col-status="{ row }">
        <MateTag :variant="row.status === 1 ? 'success' : 'info'" dot>{{ row.status === 1 ? '启用' : '停用' }}</MateTag>
      </template>
      <template #actions="{ row }">
        <button v-permission="'cms:wallpaper:edit'" class="mc-action-btn" @click="openEdit(row)">编辑</button>
        <button v-permission="'cms:wallpaper:delete'" class="mc-action-btn mc-action-btn--danger" @click="handleDelete(row)">删除</button>
      </template>
    </MateTable>

    <MateDialog v-model="editVisible" :title="form.id ? '编辑壁纸' : '新增壁纸'" :submitting="submitting" width="560px" @submit="handleSubmit">
      <MateForm ref="formRef" :schema="schema" :model-value="form" label-position="top" @update:model-value="(v: any) => Object.assign(form, v)">
        <template #field-url>
          <div class="cw-upload">
            <div v-if="form.url" class="cw-preview">
              <img :src="form.url" alt="" />
              <button class="cw-del" title="移除" @click="form.url = ''">×</button>
            </div>
            <button v-else class="cw-add" :disabled="busy" @click="fileInputRef?.click()">
              <template v-if="busy">上传中 {{ percent }}%</template>
              <template v-else><Plus :size="18" /><i>上传壁纸</i></template>
            </button>
            <input ref="fileInputRef" type="file" accept="image/*" hidden @change="onPicked" />
          </div>
          <div class="cw-hint">支持直接粘贴图片 URL 或上传(≤20MB 整传、更大自动分片)</div>
          <el-input v-model="form.url" placeholder="https://..." style="margin-top: 8px" />
        </template>
      </MateForm>
    </MateDialog>
  </MatePageCard>
</template>

<script setup lang="ts">
import { reactive, ref, onMounted } from 'vue'
import { Plus } from 'lucide-vue-next'
import { cmsAdminApi, materialApi, type CmsWallpaper, type CmsWallpaperCommand } from '@matecloud/core'
import {
  MatePageCard, MateTable, MateTag, MateSearchBar, MateDialog, MateForm, MateMessage,
  type MateColumn, type FormSchema,
} from '@matecloud/ui'
import { chunkedUpload, SINGLE_MAX } from '../system/material/chunkUpload'

defineOptions({ name: 'WallpaperList' })

const columns: MateColumn[] = [
  { prop: 'url', label: '预览', width: 96 },
  { prop: 'name', label: '名称', minWidth: 140 },
  { prop: 'category', label: '分类', width: 110 },
  { prop: 'sort', label: '排序', width: 80 },
  { prop: 'status', label: '状态', width: 90 },
]

const schema: FormSchema[] = [
  { field: 'name', label: '壁纸名称', type: 'input', span: 24, rules: [{ required: true, message: '请输入名称', trigger: 'blur' }] },
  { field: 'url', label: '壁纸图片', type: 'custom', span: 24, rules: [{ required: true, message: '请上传或填写图片地址', trigger: 'change' }] },
  { field: 'category', label: '分类', type: 'input', span: 12 },
  { field: 'sort', label: '排序', type: 'number', span: 12, props: { min: 0, precision: 0 } },
  { field: 'status', label: '状态', type: 'radio', span: 12, options: [{ label: '启用', value: 1 }, { label: '停用', value: 0 }] },
  { field: 'remark', label: '备注', type: 'input', span: 12 },
]

const loading = ref(false)
const rows = ref<CmsWallpaper[]>([])
async function loadData() {
  loading.value = true
  try { rows.value = (await cmsAdminApi.listWallpapers()).data || [] }
  catch (e: any) { MateMessage.error(e?.msg || '加载失败') }
  finally { loading.value = false }
}

const editVisible = ref(false)
const submitting = ref(false)
const formRef = ref<InstanceType<typeof MateForm>>()
const form = reactive<Record<string, any>>({})
function openEdit(row?: CmsWallpaper) {
  Object.keys(form).forEach((k) => delete form[k])
  Object.assign(form, row ? { ...row } : { status: 1, sort: 0, url: '' })
  editVisible.value = true
}

const fileInputRef = ref<HTMLInputElement>()
const busy = ref(false)
const percent = ref(0)
async function onPicked(ev: Event) {
  const file = (ev.target as HTMLInputElement).files?.[0]
  if (!file) return
  busy.value = true
  try {
    if (file.size > SINGLE_MAX) {
      const item = await chunkedUpload(file, 'image', undefined, (p) => { percent.value = p })
      form.url = item.url
    } else {
      const rep = await materialApi.uploadSingle(file, 'image', undefined, (p) => { percent.value = p })
      form.url = rep.data.url
    }
  } catch (e: any) { MateMessage.error(e?.msg || '上传失败') }
  finally { busy.value = false; percent.value = 0 }
}

async function handleSubmit() {
  const valid = await formRef.value?.validate()
  if (!valid) return
  submitting.value = true
  const command: CmsWallpaperCommand = {
    name: form.name, url: form.url, category: form.category || undefined,
    sort: form.sort != null ? Number(form.sort) : undefined,
    status: form.status, remark: form.remark || undefined,
  }
  try {
    if (form.id) await cmsAdminApi.updateWallpaper(form.id, command)
    else await cmsAdminApi.createWallpaper(command)
    MateMessage.success(form.id ? '已保存' : '已新增')
    editVisible.value = false
    loadData()
  } catch (e: any) { MateMessage.error(e?.msg || '保存失败') }
  finally { submitting.value = false }
}

async function handleDelete(row: CmsWallpaper) {
  try {
    await cmsAdminApi.deleteWallpaper(row.id)
    MateMessage.success('已删除')
    loadData()
  } catch (e: any) { MateMessage.error(e?.msg || '删除失败') }
}

onMounted(loadData)
</script>

<style scoped>
.cw-total { color: #909399; font-size: 13px; margin-right: auto; }
.cw-thumb { width: 40px; height: 60px; border-radius: 6px; object-fit: cover; display: block; }
.cw-upload { display: flex; }
.cw-preview { position: relative; width: 96px; height: 140px; border-radius: 8px; overflow: hidden; border: 1px solid var(--el-border-color, #dcdfe6); }
.cw-preview img { width: 100%; height: 100%; object-fit: cover; display: block; }
.cw-del { position: absolute; top: 2px; right: 2px; width: 18px; height: 18px; line-height: 16px; border: none; border-radius: 50%; background: rgba(0, 0, 0, 0.55); color: #fff; cursor: pointer; font-size: 13px; padding: 0; }
.cw-add { width: 96px; height: 140px; border: 1px dashed var(--el-border-color, #dcdfe6); border-radius: 8px; background: transparent; color: #909399; cursor: pointer; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 2px; font-size: 12px; }
.cw-add:hover { border-color: var(--el-color-primary, #409eff); color: var(--el-color-primary, #409eff); }
.cw-add i { font-style: normal; }
.cw-hint { margin-top: 6px; font-size: 12px; color: #909399; }
</style>
