<template>
  <MatePageCard title="商城商品" description="会员套餐 / 虚拟商品 / 实物商品(预留)的上下架与权益配置">
    <MateSearchBar @search="handleSearch" @reset="handleReset">
      <MateInput v-model="query.keyword" placeholder="商品名称" clearable style="width: 220px" @enter="handleSearch">
        <template #prefix><Search :size="14" /></template>
      </MateInput>
      <el-select v-model="query.type" placeholder="类型" clearable style="width: 130px">
        <el-option label="会员套餐" :value="1" /><el-option label="虚拟商品" :value="2" /><el-option label="实物商品" :value="3" />
      </el-select>
      <el-select v-model="query.category" placeholder="品类" clearable style="width: 130px">
        <el-option v-for="c in categories" :key="c" :label="c" :value="c" />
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
      <template #col-category="{ row }">
        <MateTag v-if="row.category" variant="info">{{ row.category }}</MateTag>
        <span v-else>—</span>
      </template>
      <template #col-images="{ row }">
        <img v-if="row.coverUrl" :src="row.coverUrl" class="sp-thumb" alt="" />
        <span v-else>—</span>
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

    <MateDialog v-model="editVisible" :title="form.id ? '编辑商品' : '新增商品'" :submitting="submitting" width="680px" @submit="handleSubmit">
      <MateForm ref="formRef" :schema="schema" :model-value="form" label-position="top" @update:model-value="(v: any) => Object.assign(form, v)">
        <!-- 轮播图: 多图上传, 首图自动作为封面 -->
        <template #field-images>
          <div class="sp-images">
            <div v-for="(url, i) in imageList" :key="url + i" class="sp-img-cell">
              <img :src="url" alt="" />
              <span v-if="i === 0" class="sp-img-cover">封面</span>
              <button class="sp-img-del" title="移除" @click="imageList.splice(i, 1)">×</button>
            </div>
            <button class="sp-img-add" :disabled="imgBusy" @click="pickImages()">
              <template v-if="imgBusy">上传中 {{ imgPercent }}%</template>
              <template v-else><Plus :size="18" /><i>多图</i></template>
            </button>
          </div>
          <div class="sp-hint">第一张自动作为封面; 支持多选, 单张 ≤20MB 直传、更大自动分片</div>
          <input ref="imgInputRef" type="file" accept="image/*" multiple hidden @change="onImagesPicked" />
        </template>

        <!-- 主视频: 大文件分片直传 -->
        <template #field-videoUrl>
          <div v-if="form.videoUrl" class="sp-video-box">
            <video :src="form.videoUrl" controls class="sp-video" />
            <button class="sp-img-del sp-video-del" title="移除视频" @click="form.videoUrl = ''">×</button>
          </div>
          <div v-else>
            <button class="sp-img-add" :disabled="videoBusy" @click="videoInputRef?.click()">
              <template v-if="videoBusy">上传中 {{ videoPercent }}%</template>
              <template v-else><Plus :size="18" /><i>上传视频</i></template>
            </button>
            <input ref="videoInputRef" type="file" accept="video/*" hidden @change="onVideoPicked" />
          </div>
          <div class="sp-hint">可选; 详情页头部轮播后展示。超 20MB 自动分片直传</div>
        </template>
      </MateForm>
    </MateDialog>
  </MatePageCard>
</template>

<script setup lang="ts">
import { reactive, ref, computed, onMounted } from 'vue'
import { Search, Plus } from 'lucide-vue-next'
import { materialApi, shopAdminApi, type ShopProduct, type ShopProductCommand } from '@matecloud/core'
import {
  MatePageCard, MateTable, MateInput, MateTag, MateSearchBar, MatePagination,
  MateDialog, MateForm, MateMessage, type MateColumn, type FormSchema,
} from '@matecloud/ui'
import { chunkedUpload, SINGLE_MAX } from '../system/material/chunkUpload'

defineOptions({ name: 'ShopProductList' })

const columns: MateColumn[] = [
  { prop: 'name', label: '商品名称', minWidth: 150 },
  { prop: 'type', label: '类型', width: 96 },
  { prop: 'category', label: '品类', width: 90 },
  { prop: 'images', label: '主图', width: 76 },
  { prop: 'price', label: '价格', width: 126 },
  { prop: 'durationDays', label: '会员天数', width: 88 },
  { prop: 'benefits', label: '权益标签', minWidth: 160 },
  { prop: 'sales', label: '销量', width: 72 },
  { prop: 'status', label: '状态', width: 88 },
]

function typeLabel(t: number) { return t === 1 ? '会员套餐' : t === 2 ? '虚拟商品' : '实物商品' }
function parseBenefits(json?: string): string[] {
  if (!json) return []
  try { const arr = JSON.parse(json); return Array.isArray(arr) ? arr.map(String) : [] } catch { return [] }
}
function parseImages(json?: string): string[] {
  if (!json) return []
  try { const arr = JSON.parse(json); return Array.isArray(arr) ? arr.map(String).filter(Boolean) : [] } catch { return [] }
}

const loading = ref(false)
const rows = ref<ShopProduct[]>([])
const total = ref(0)
const categories = ref<string[]>([])
const query = reactive<{ keyword: string; type?: number; status?: number; category?: string; pageNum: number; pageSize: number }>({ keyword: '', type: undefined, status: undefined, category: undefined, pageNum: 1, pageSize: 20 })

async function loadData() {
  loading.value = true
  try {
    const res = await shopAdminApi.pageProducts({ ...query })
    rows.value = res.data.list
    total.value = res.data.total
  } catch (e: any) { MateMessage.error(e?.msg || '加载失败') }
  finally { loading.value = false }
}
async function loadCategories() {
  try { categories.value = (await shopAdminApi.listCategories()).data || [] } catch { /* 候选失败不阻塞 */ }
}
function handleSearch() { query.pageNum = 1; loadData() }
function handleReset() { query.keyword = ''; query.type = undefined; query.status = undefined; query.category = undefined; handleSearch() }

// ---- 新增/编辑 ----
const editVisible = ref(false)
const submitting = ref(false)
const formRef = ref<InstanceType<typeof MateForm>>()
const form = reactive<Record<string, any>>({})
const imageList = ref<string[]>([])
// 品类候选来自已用商品, 加载后需响应式刷新 schema
const schema = computed<FormSchema[]>(() => [
  { field: 'name', label: '商品名称', type: 'input', span: 12, rules: [{ required: true, message: '请输入商品名称', trigger: 'blur' }] },
  { field: 'subtitle', label: '副标题', type: 'input', span: 12 },
  {
    field: 'type', label: '商品类型', type: 'select', span: 8,
    options: [{ label: '会员套餐', value: 1 }, { label: '虚拟商品', value: 2 }, { label: '实物商品', value: 3 }],
    rules: [{ required: true, message: '请选择类型', trigger: 'change' }],
  },
  {
    field: 'category', label: '业务品类', type: 'select', span: 8,
    options: categories.value.map((c) => ({ label: c, value: c })),
    props: { filterable: true, allowCreate: true, defaultFirstOption: true, placeholder: '选择或输入新品类' },
    visible: (m) => m.type !== 1,
  },
  { field: 'price', label: '售价(元)', type: 'number', span: 8, props: { min: 0, precision: 2 }, rules: [{ required: true, message: '请输入售价', trigger: 'blur' }] },
  { field: 'originalPrice', label: '划线价(元)', type: 'number', span: 8, props: { min: 0, precision: 2 } },
  { field: 'durationDays', label: '会员天数', type: 'number', span: 8, props: { min: 0, precision: 0 }, visible: (m) => m.type === 1 },
  { field: 'pointsGift', label: '赠送积分', type: 'number', span: 8, props: { min: 0, precision: 0 } },
  { field: 'sort', label: '排序', type: 'number', span: 8, props: { min: 0, precision: 0 } },
  { field: 'tag', label: '角标文案', type: 'input', span: 12, placeholder: '如: 超值特惠' },
  { field: 'benefitsText', label: '权益标签(逗号分隔)', type: 'input', span: 12, placeholder: '如: 享文档+AI权益, 专属客服' },
  { field: 'images', label: '轮播图(最多 8 张)', type: 'custom', span: 24 },
  { field: 'videoUrl', label: '主视频', type: 'custom', span: 24 },
  { field: 'detail', label: '图文详情', type: 'textarea', span: 24, props: { rows: 3 } },
  { field: 'status', label: '上架状态', type: 'radio', span: 12, options: [{ label: '上架', value: 1 }, { label: '下架', value: 2 }] },
  { field: 'remark', label: '备注', type: 'input', span: 12 },
])

function openEdit(row?: ShopProduct) {
  Object.keys(form).forEach((k) => delete form[k])
  Object.assign(form, row
    ? { ...row, benefitsText: parseBenefits(row.benefits).join(', ') }
    : { type: 1, status: 1, sort: 0, price: undefined, pointsGift: 0, durationDays: 365 })
  imageList.value = row ? (parseImages(row.images).length ? parseImages(row.images) : [row.coverUrl].filter(Boolean) as string[]) : []
  editVisible.value = true
}

// ---- 上传(复用素材库通道: ≤20MB 整传, 视频等大文件分片直传) ----
const imgInputRef = ref<HTMLInputElement>()
const videoInputRef = ref<HTMLInputElement>()
const imgBusy = ref(false)
const imgPercent = ref(0)
const videoBusy = ref(false)
const videoPercent = ref(0)

function pickImages() {
  const imgInput = imgInputRef.value
  if (imgInput) { imgInput.value = ''; imgInput.click() }
}

async function uploadMedia(file: File, type: 'image' | 'video', onPercent: (p: number) => void): Promise<string> {
  if (file.size > SINGLE_MAX) {
    const item = await chunkedUpload(file, type, undefined, onPercent)
    return item.url
  }
  const rep = await materialApi.uploadSingle(file, type, undefined, onPercent)
  return rep.data.url
}

async function onImagesPicked(ev: Event) {
  const files = Array.from((ev.target as HTMLInputElement).files || [])
  const room = 8 - imageList.value.length
  if (room <= 0) { MateMessage.warning('最多 8 张轮播图'); return }
  imgBusy.value = true
  try {
    for (const file of files.slice(0, room)) {
      imageList.value.push(await uploadMedia(file, 'image', (p) => { imgPercent.value = p }))
    }
  } catch (e: any) { MateMessage.error(e?.msg || '图片上传失败') }
  finally { imgBusy.value = false; imgPercent.value = 0 }
}

async function onVideoPicked(ev: Event) {
  const file = (ev.target as HTMLInputElement).files?.[0]
  if (!file) return
  videoBusy.value = true
  try {
    form.videoUrl = await uploadMedia(file, 'video', (p) => { videoPercent.value = p })
  } catch (e: any) { MateMessage.error(e?.msg || '视频上传失败') }
  finally { videoBusy.value = false; videoPercent.value = 0 }
}

async function handleSubmit() {
  const valid = await formRef.value?.validate()
  if (!valid) return
  submitting.value = true
  const benefits = String(form.benefitsText || '')
    .split(/[,，]/).map((s) => s.trim()).filter(Boolean)
  const command: ShopProductCommand = {
    name: form.name, subtitle: form.subtitle || undefined, type: form.type,
    category: form.type === 1 ? undefined : (form.category || undefined),
    price: Number(form.price), originalPrice: form.originalPrice != null ? Number(form.originalPrice) : undefined,
    durationDays: form.durationDays != null ? Number(form.durationDays) : undefined,
    pointsGift: form.pointsGift != null ? Number(form.pointsGift) : undefined,
    tag: form.tag || undefined, benefits: JSON.stringify(benefits),
    images: imageList.value.length ? JSON.stringify(imageList.value) : undefined,
    coverUrl: imageList.value[0] || undefined,
    videoUrl: form.videoUrl || undefined,
    detail: form.detail || undefined,
    status: form.status, sort: form.sort != null ? Number(form.sort) : undefined, remark: form.remark || undefined,
  }
  try {
    if (form.id) await shopAdminApi.updateProduct(form.id, command)
    else await shopAdminApi.createProduct(command)
    MateMessage.success(form.id ? '已保存' : '已新增')
    editVisible.value = false
    loadData(); loadCategories()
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

onMounted(() => { loadData(); loadCategories() })
</script>

<style scoped>
.sp-price { color: #e6a23c; font-weight: 600; }
.sp-origin { margin-left: 6px; color: #b3b3b3; font-size: 12px; }
.sp-benefit { margin: 0 4px 2px 0; }
.sp-thumb { width: 48px; height: 48px; border-radius: 6px; object-fit: cover; display: block; }
.sp-images { display: flex; flex-wrap: wrap; gap: 8px; }
.sp-img-cell { position: relative; width: 76px; height: 76px; border-radius: 8px; overflow: hidden; border: 1px solid var(--el-border-color, #dcdfe6); }
.sp-img-cell img { width: 100%; height: 100%; object-fit: cover; display: block; }
.sp-img-cover { position: absolute; left: 0; bottom: 0; padding: 0 6px; font-size: 11px; color: #fff; background: rgba(0, 0, 0, 0.55); border-radius: 0 6px 0 0; }
.sp-img-del { position: absolute; top: 2px; right: 2px; width: 18px; height: 18px; line-height: 16px; border: none; border-radius: 50%; background: rgba(0, 0, 0, 0.55); color: #fff; cursor: pointer; font-size: 13px; padding: 0; }
.sp-img-add { width: 76px; height: 76px; border: 1px dashed var(--el-border-color, #dcdfe6); border-radius: 8px; background: transparent; color: #909399; cursor: pointer; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 2px; font-size: 12px; }
.sp-img-add:hover { border-color: var(--el-color-primary, #409eff); color: var(--el-color-primary, #409eff); }
.sp-img-add i { font-style: normal; }
.sp-video-box { position: relative; display: inline-block; }
.sp-video { width: 260px; max-height: 150px; border-radius: 8px; background: #000; display: block; }
.sp-video-del { top: 4px; right: 4px; }
.sp-hint { margin-top: 6px; font-size: 12px; color: #909399; }
</style>
