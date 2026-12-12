<template>
  <div class="material-container">
    <!-- 页面标题 -->
    <div class="page-header">
      <div class="header-title">
        <el-icon class="title-icon"><PictureRounded /></el-icon>
        <div class="title-text">
          <h2>素材库</h2>
          <p>管理图片、文本、小程序、视频、链接等素材内容</p>
        </div>
      </div>
      <el-button type="primary" class="sci-btn-primary add-btn" @click="handleAdd">
        <el-icon><Plus /></el-icon>新增素材
      </el-button>
    </div>

    <!-- 搜索栏 -->
    <div class="sci-card search-card">
      <div class="card-glow"></div>
      <div class="card-border"></div>
      <div class="card-content">
        <el-form :inline="true" :model="searchForm">
          <el-form-item label="关键字">
            <el-input
              v-model="searchForm.keyword"
              placeholder="请输入素材名称"
              clearable
              class="sci-input-sm"
              style="width: 280px"
              @keyup.enter="handleSearch"
            >
              <template #prefix>
                <el-icon><Search /></el-icon>
              </template>
            </el-input>
          </el-form-item>
          <el-form-item label="素材类型">
            <el-select
              v-model="searchForm.type"
              placeholder="请选择类型"
              clearable
              class="sci-select"
              style="width: 160px"
              @change="handleSearch"
            >
              <el-option
                v-for="item in typeOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" class="sci-btn-primary" @click="handleSearch">
              <el-icon><Search /></el-icon>查询
            </el-button>
            <el-button class="sci-btn-default" @click="handleReset">
              <el-icon><RefreshRight /></el-icon>重置
            </el-button>
          </el-form-item>
        </el-form>
      </div>
    </div>

    <!-- 数据表格 -->
    <div class="sci-card table-card">
      <div class="card-glow"></div>
      <div class="card-border"></div>
      <div class="card-content">
        <el-table :data="tableData" v-loading="loading" class="sci-table">
          <el-table-column type="index" label="序号" width="70" align="center" />
          <el-table-column prop="name" label="素材名称" min-width="180" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="text-primary">{{ row.name }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="type" label="素材类型" width="120" align="center">
            <template #default="{ row }">
              <el-tag size="small" :color="typeColor(row.type)" effect="dark" class="type-tag">
                {{ typeMap[row.type] || '未知' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="content" label="素材内容" min-width="260" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="content-preview">{{ formatContentPreview(row.content) }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="createTime" label="创建时间" min-width="170" />
          <el-table-column label="操作" width="200" fixed="right" align="center">
            <template #default="{ row }">
              <div class="action-btns">
                <el-button link class="action-btn action-detail" @click="handleDetail(row)">
                  详情
                </el-button>
                <el-button link class="action-btn action-edit" @click="handleEdit(row)">
                  编辑
                </el-button>
                <el-button link class="action-btn action-delete" @click="handleDelete(row)">
                  删除
                </el-button>
              </div>
            </template>
          </el-table-column>
        </el-table>

        <!-- 分页 -->
        <div class="pagination">
          <el-pagination
            v-model:current-page="pagination.pageNum"
            v-model:page-size="pagination.pageSize"
            :page-sizes="[10, 20, 50, 100]"
            :total="pagination.total"
            layout="total, sizes, prev, pager, next, jumper"
            @size-change="handleSizeChange"
            @current-change="handleCurrentChange"
          />
        </div>
      </div>
    </div>

    <!-- 新增/编辑弹窗 -->
    <el-dialog
      v-model="dialogVisible"
      :title="dialogTitle"
      width="560px"
      destroy-on-close
      class="sci-dialog"
    >
      <el-form :model="materialForm" :rules="materialRules" ref="materialFormRef" label-width="90px">
        <el-form-item label="素材名称" prop="name">
          <el-input v-model="materialForm.name" placeholder="请输入素材名称" class="sci-input" />
        </el-form-item>
        <el-form-item label="素材类型" prop="type">
          <el-select v-model="materialForm.type" placeholder="请选择素材类型" class="sci-select" style="width: 100%">
            <el-option
              v-for="item in typeOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="素材内容" prop="content">
          <el-input
            v-model="materialForm.content"
            type="textarea"
            :rows="8"
            placeholder="请输入 JSON 格式的素材内容"
            class="sci-textarea"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button class="sci-btn-default" @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" class="sci-btn-primary" :loading="submitLoading" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <!-- 详情弹窗 -->
    <el-dialog v-model="detailVisible" title="素材详情" width="600px" class="sci-dialog">
      <el-descriptions :column="1" border class="sci-descriptions">
        <el-descriptions-item label="素材名称">{{ detailData.name }}</el-descriptions-item>
        <el-descriptions-item label="素材类型">
          <el-tag size="small" :color="typeColor(detailData.type)" effect="dark" class="type-tag">
            {{ typeMap[detailData.type] || '未知' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="创建时间">{{ detailData.createTime }}</el-descriptions-item>
        <el-descriptions-item label="更新时间">{{ detailData.updateTime }}</el-descriptions-item>
        <el-descriptions-item label="素材内容">
          <!-- 图片预览 -->
          <div v-if="detailData.type === 1" class="media-preview">
            <el-image
              :src="getContentUrl(detailData.content)"
              :preview-src-list="[getContentUrl(detailData.content)]"
              fit="contain"
              class="preview-image"
            />
          </div>
          <!-- 视频预览 -->
          <div v-else-if="detailData.type === 4" class="media-preview">
            <video
              :src="getVideoUrl(detailData.content)"
              :poster="getVideoThumbUrl(detailData.content)"
              controls
              class="preview-video"
            />
            <div v-if="getVideoDuration(detailData.content)" class="media-meta">
              时长：{{ getVideoDuration(detailData.content) }} 秒
            </div>
          </div>
          <!-- 文件下载 -->
          <div v-else-if="detailData.type === 6" class="file-preview">
            <el-icon class="file-icon"><Document /></el-icon>
            <div class="file-info">
              <div class="file-name">{{ getFileName(detailData.content) || detailData.name }}</div>
              <el-link type="primary" :href="getContentUrl(detailData.content)" target="_blank" class="file-link">
                点击下载 / 预览
              </el-link>
            </div>
          </div>
          <!-- 文本 -->
          <div v-else-if="detailData.type === 2" class="text-preview">
            {{ getTextContent(detailData.content) }}
          </div>
          <!-- 链接 -->
          <div v-else-if="detailData.type === 5" class="link-preview">
            <div v-if="getLinkTitle(detailData.content)" class="link-title">{{ getLinkTitle(detailData.content) }}</div>
            <div v-if="getLinkDesc(detailData.content)" class="link-desc">{{ getLinkDesc(detailData.content) }}</div>
            <el-link type="primary" :href="getContentUrl(detailData.content)" target="_blank">
              {{ getContentUrl(detailData.content) }}
            </el-link>
          </div>
          <!-- 默认/小程序：展示 JSON -->
          <div v-else>
            <pre class="json-preview">{{ formatJson(detailData.content) }}</pre>
          </div>
        </el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup>
import { reactive, ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { pageList, getById, addMaterial, updateMaterial, deleteMaterial } from '@/api/material'

// 素材类型选项
const typeOptions = [
  { value: 1, label: '图片' },
  { value: 2, label: '文本' },
  { value: 3, label: '小程序' },
  { value: 4, label: '视频' },
  { value: 5, label: '链接' },
  { value: 6, label: '文件' }
]

const typeMap = {
  1: '图片',
  2: '文本',
  3: '小程序',
  4: '视频',
  5: '链接',
  6: '文件'
}

const typeColors = {
  1: '#5b8cff',
  2: '#67c23a',
  3: '#a855f7',
  4: '#f59e0b',
  5: '#409eff',
  6: '#f56c6c'
}

const typeColor = (type) => typeColors[type] || '#909399'

// 搜索表单
const searchForm = reactive({
  keyword: '',
  type: null
})

// 表格数据
const tableData = ref([])
const loading = ref(false)

// 分页信息
const pagination = reactive({
  pageNum: 1,
  pageSize: 10,
  total: 0
})

// 弹窗相关
const dialogVisible = ref(false)
const dialogTitle = ref('新增素材')
const isEdit = ref(false)
const materialFormRef = ref()
const submitLoading = ref(false)
const materialForm = reactive({
  id: null,
  name: '',
  type: 1,
  content: ''
})

// 表单校验规则
const materialRules = {
  name: [
    { required: true, message: '请输入素材名称', trigger: 'blur' },
    { max: 255, message: '素材名称长度不能超过 255 个字符', trigger: 'blur' }
  ],
  type: [
    { required: true, message: '请选择素材类型', trigger: 'change' }
  ],
  content: [
    { required: true, message: '请输入素材内容', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (!value) {
          callback()
          return
        }
        try {
          JSON.parse(value)
          callback()
        } catch (e) {
          callback(new Error('素材内容必须是合法的 JSON 格式'))
        }
      },
      trigger: 'blur'
    }
  ]
}

// 详情弹窗
const detailVisible = ref(false)
const detailData = ref({})

// 获取素材列表
const fetchData = async () => {
  loading.value = true
  try {
    const res = await pageList({
      pageNum: pagination.pageNum,
      pageSize: pagination.pageSize,
      keyword: searchForm.keyword,
      type: searchForm.type
    })
    tableData.value = res.data.list
    pagination.total = res.data.total
  } finally {
    loading.value = false
  }
}

// 查询
const handleSearch = () => {
  pagination.pageNum = 1
  fetchData()
}

// 重置
const handleReset = () => {
  searchForm.keyword = ''
  searchForm.type = null
  pagination.pageNum = 1
  fetchData()
}

// 分页大小变化
const handleSizeChange = (size) => {
  pagination.pageSize = size
  fetchData()
}

// 页码变化
const handleCurrentChange = (page) => {
  pagination.pageNum = page
  fetchData()
}

// 打开新增弹窗
const handleAdd = () => {
  isEdit.value = false
  dialogTitle.value = '新增素材'
  resetForm()
  dialogVisible.value = true
}

// 打开编辑弹窗
const handleEdit = async (row) => {
  isEdit.value = true
  dialogTitle.value = '编辑素材'
  resetForm()
  try {
    const res = await getById(row.id)
    Object.assign(materialForm, res.data)
    dialogVisible.value = true
  } catch (error) {
    console.error(error)
  }
}

// 查看详情
const handleDetail = async (row) => {
  try {
    const res = await getById(row.id)
    detailData.value = res.data
    detailVisible.value = true
  } catch (error) {
    console.error(error)
  }
}

// 删除素材
const handleDelete = (row) => {
  ElMessageBox.confirm(`确定要删除素材【${row.name}】吗？`, '系统提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
    confirmButtonClass: 'el-button--danger'
  }).then(async () => {
    await deleteMaterial(row.id)
    ElMessage.success('删除成功')
    fetchData()
  })
}

// 提交表单
const handleSubmit = () => {
  materialFormRef.value.validate(async (valid) => {
    if (!valid) return
    submitLoading.value = true
    try {
      if (isEdit.value) {
        await updateMaterial(materialForm)
        ElMessage.success('修改成功')
      } else {
        await addMaterial(materialForm)
        ElMessage.success('新增成功')
      }
      dialogVisible.value = false
      fetchData()
    } finally {
      submitLoading.value = false
    }
  })
}

// 重置表单
const resetForm = () => {
  materialForm.id = null
  materialForm.name = ''
  materialForm.type = 1
  materialForm.content = ''
}

// 格式化 JSON 预览
const formatJson = (content) => {
  if (!content) return ''
  try {
    return JSON.stringify(JSON.parse(content), null, 2)
  } catch (e) {
    return content
  }
}

// 内容预览（单行）
const formatContentPreview = (content) => {
  if (!content) return '-'
  try {
    const obj = JSON.parse(content)
    if (typeof obj === 'string') return obj
    if (obj.fileName && obj.url) return `${obj.fileName} · ${obj.url}`
    if (obj.fileName) return obj.fileName
    if (obj.text) return obj.text
    if (obj.url) return obj.url
    if (obj.title) return obj.title
    return JSON.stringify(obj)
  } catch (e) {
    return content
  }
}

// 解析素材 content JSON
const parseContent = (content) => {
  if (!content) return {}
  try {
    return JSON.parse(content)
  } catch (e) {
    return { url: content }
  }
}

// 获取通用 URL（图片/文件/链接）
const getContentUrl = (content) => {
  const obj = parseContent(content)
  return obj.imgUrl || obj.imageUrl || obj.videoUrl || obj.fileUrl || obj.url || content
}

// 获取视频 URL
const getVideoUrl = (content) => {
  const obj = parseContent(content)
  return obj.videoUrl || obj.url || content
}

// 获取视频封面
const getVideoThumbUrl = (content) => {
  const obj = parseContent(content)
  return obj.thumbUrl || ''
}

// 获取视频时长
const getVideoDuration = (content) => {
  const obj = parseContent(content)
  return obj.videoDuration || 0
}

// 获取文件名称
const getFileName = (content) => {
  const obj = parseContent(content)
  return obj.fileName || ''
}

// 获取文本内容
const getTextContent = (content) => {
  const obj = parseContent(content)
  return obj.text || content
}

// 获取链接标题/描述
const getLinkTitle = (content) => {
  const obj = parseContent(content)
  return obj.title || ''
}
const getLinkDesc = (content) => {
  const obj = parseContent(content)
  return obj.desc || obj.description || ''
}

onMounted(() => {
  fetchData()
})
</script>

<style lang="scss" scoped>
.material-container {
  min-height: 100%;
  padding-bottom: 20px;
  background: transparent;
}

/* 页面标题 */
.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24px;
  padding: 24px;
  border-radius: 20px;
  background: rgba(21, 28, 44, 0.5);
  backdrop-filter: blur(20px);
  border: 1px solid rgba(91, 140, 255, 0.15);
}

.header-title {
  display: flex;
  align-items: center;
  gap: 16px;
}

.title-icon {
  width: 48px;
  height: 48px;
  border-radius: 14px;
  background: linear-gradient(135deg, #f59e0b, #ef4444);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #f1f5f9;
  font-size: 24px;
  box-shadow: 0 0 20px rgba(245, 158, 11, 0.25);
}

.title-text h2 {
  font-size: 20px;
  font-weight: 700;
  color: #f1f5f9;
  margin-bottom: 6px;
  letter-spacing: 1px;
}

.title-text p {
  font-size: 13px;
  color: #64748b;
}

.add-btn {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 12px 22px;
  font-size: 14px;
  letter-spacing: 1px;
}

.search-card {
  margin-bottom: 20px;
}

/* 科技卡片 */
.sci-card {
  position: relative;
  border-radius: 20px;
  background: rgba(21, 28, 44, 0.45);
  backdrop-filter: blur(20px);
  border: 1px solid rgba(91, 140, 255, 0.12);
  overflow: hidden;
}

.card-glow {
  position: absolute;
  top: -50%;
  left: -50%;
  width: 200%;
  height: 200%;
  background: radial-gradient(circle at 50% 50%, rgba(148, 163, 184, 0.05) 0%, transparent 50%);
  pointer-events: none;
}

.card-border {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  border-radius: 20px;
  padding: 1.5px;
  background: linear-gradient(135deg, rgba(91, 140, 255, 0.2), rgba(168, 85, 247, 0.12), rgba(91, 140, 255, 0.2));
  -webkit-mask: linear-gradient(#f1f5f9 0 0) content-box, linear-gradient(#f1f5f9 0 0);
  -webkit-mask-composite: xor;
  mask-composite: exclude;
  pointer-events: none;
}

.card-content {
  position: relative;
  padding: 22px 26px;
  z-index: 1;
}

/* 科技按钮 */
.sci-btn-primary {
  background: linear-gradient(135deg, #5b8cff 0%, #3b82f6 50%, #5b8cff 100%) !important;
  border: none !important;
  border-radius: 10px !important;
  transition: all 0.3s ease !important;
}

.sci-btn-primary:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 25px rgba(91, 140, 255, 0.21) !important;
}

.sci-btn-default {
  background: #1e293b !important;
  border: 1px solid rgba(91, 140, 255, 0.2) !important;
  color: #cbd5e1 !important;
  border-radius: 10px !important;
  transition: all 0.3s ease !important;
}

.sci-btn-default:hover {
  background: rgba(148, 163, 184, 0.1) !important;
  border-color: rgba(91, 140, 255, 0.3) !important;
  color: #f1f5f9 !important;
}

/* 小输入框 */
:deep(.sci-input-sm .el-input__wrapper) {
  background: rgba(0, 0, 0, 0.25) !important;
  border: 1px solid rgba(91, 140, 255, 0.2) !important;
  box-shadow: 0 0 0 1px rgba(148, 163, 184, 0.1) inset !important;
  border-radius: 12px !important;
  transition: all 0.3s ease !important;
}

:deep(.sci-input-sm .el-input__wrapper:hover) {
  border-color: rgba(91, 140, 255, 0.3) !important;
}

:deep(.sci-input-sm .el-input__wrapper.is-focus) {
  border-color: rgba(91, 140, 255, 0.5) !important;
  box-shadow: 0 0 0 1px rgba(91, 140, 255, 0.2) inset, 0 0 20px rgba(91, 140, 255, 0.12) !important;
}

:deep(.sci-input-sm .el-input__inner) {
  color: #f1f5f9 !important;
}

:deep(.sci-input-sm .el-input__inner::placeholder) {
  color: #475569 !important;
}

:deep(.sci-input-sm .el-input__prefix-inner) {
  color: rgba(91, 140, 255, 0.5) !important;
  margin-right: 6px;
}

/* 下拉选择框 */
:deep(.sci-select .el-input__wrapper) {
  background: rgba(0, 0, 0, 0.25) !important;
  border: 1px solid rgba(91, 140, 255, 0.2) !important;
  box-shadow: 0 0 0 1px rgba(148, 163, 184, 0.1) inset !important;
  border-radius: 12px !important;
}

:deep(.sci-select .el-input__inner) {
  color: #f1f5f9 !important;
}

:deep(.sci-select .el-input__inner::placeholder) {
  color: #475569 !important;
}

:deep(.sci-select .el-select__caret) {
  color: rgba(91, 140, 255, 0.5) !important;
}

/* 表格 */
:deep(.sci-table),
:deep(.sci-table .el-table__inner-wrapper),
:deep(.sci-table .el-table__body-wrapper),
:deep(.sci-table .el-table__header-wrapper),
:deep(.sci-table .el-table__body),
:deep(.sci-table .el-table__header) {
  background: transparent !important;
}

:deep(.sci-table) {
  border-radius: 12px;
  overflow: hidden;
}

:deep(.sci-table .el-table__header-wrapper th) {
  background: rgba(148, 163, 184, 0.1) !important;
  color: #5b8cff !important;
  font-weight: 600;
  font-size: 13px;
  letter-spacing: 1px;
  border-bottom: 1px solid rgba(91, 140, 255, 0.15) !important;
  padding: 14px 0 !important;
}

:deep(.sci-table .el-table__body-wrapper td) {
  background: transparent !important;
  color: #e2e8f0 !important;
  border-bottom: 1px solid rgba(148, 163, 184, 0.06) !important;
  padding: 18px 0 !important;
  line-height: 1.6 !important;
  transition: all 0.3s ease;
}

:deep(.sci-table .el-table__body-wrapper tr) {
  transition: all 0.3s ease;
  background: transparent !important;
}

:deep(.sci-table .el-table__body-wrapper tr:hover td) {
  background: rgba(148, 163, 184, 0.08) !important;
  color: #f1f5f9 !important;
}

:deep(.sci-table .el-table__body-wrapper tr.el-table__row--striped td) {
  background: rgba(148, 163, 184, 0.02) !important;
}

:deep(.sci-table::before) {
  display: none;
}

:deep(.sci-table .el-table__inner-wrapper::before) {
  display: none;
}

:deep(.sci-table .el-table__empty-block) {
  background: transparent !important;
}

:deep(.sci-table .el-scrollbar),
:deep(.sci-table .el-scrollbar__wrap),
:deep(.sci-table .el-scrollbar__view) {
  background: transparent !important;
}

:deep(.sci-table .el-table__fixed),
:deep(.sci-table .el-table__fixed-right),
:deep(.sci-table .el-table__fixed-right-patch),
:deep(.sci-table .el-table__fixed-body-wrapper),
:deep(.sci-table .el-table__fixed-header-wrapper) {
  background: transparent !important;
}

:deep(.sci-table .el-table__fixed-body-wrapper td),
:deep(.sci-table .el-table__fixed-header-wrapper th) {
  background: transparent !important;
}

:deep(.sci-table .el-table__fixed-body-wrapper tr:hover td) {
  background: rgba(148, 163, 184, 0.08) !important;
}

.text-primary {
  color: #5b8cff;
  font-weight: 500;
}

.content-preview {
  color: #94a3b8;
  font-size: 13px;
}

/* 类型标签 */
.type-tag {
  border: none !important;
  color: #f1f5f9 !important;
  font-weight: 500;
}

:deep(.action-btn) {
  background: transparent !important;
  border-color: transparent !important;
  box-shadow: none !important;
  padding: 4px 6px !important;
  font-size: 13px;
  transition: all 0.25s ease;
}

:deep(.action-btn.is-hovering),
:deep(.action-btn:hover),
:deep(.action-btn:focus),
:deep(.action-btn:active) {
  background: transparent !important;
  border-color: transparent !important;
  box-shadow: none !important;
}

/* 操作按钮 */
.action-btns {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 10px;
  flex-wrap: wrap;
}

.action-detail {
  color: #5b8cff !important;
}

.action-detail:hover {
  color: #8cb3ff !important;
}

.action-edit {
  color: #a855f7 !important;
}

.action-edit:hover {
  color: #c084fc !important;
}

.action-delete {
  color: #f56c6c !important;
}

.action-delete:hover {
  color: #ff8585 !important;
}

/* 分页 */
.pagination {
  display: flex;
  justify-content: flex-end;
  margin-top: 24px;
  padding-top: 16px;
  border-top: 1px solid rgba(148, 163, 184, 0.08);
}

:deep(.pagination .el-pagination) {
  color: #94a3b8 !important;
}

:deep(.pagination .el-pagination .el-pager li) {
  background: rgba(148, 163, 184, 0.08) !important;
  border: 1px solid rgba(91, 140, 255, 0.15) !important;
  color: #cbd5e1 !important;
  border-radius: 8px !important;
  transition: all 0.3s ease !important;
}

:deep(.pagination .el-pagination .el-pager li:hover) {
  background: rgba(91, 140, 255, 0.15) !important;
  border-color: rgba(91, 140, 255, 0.25) !important;
}

:deep(.pagination .el-pagination .el-pager li.is-active) {
  background: linear-gradient(135deg, #5b8cff, #5b8cff) !important;
  color: #f1f5f9 !important;
  border-color: transparent !important;
  box-shadow: 0 0 12px rgba(91, 140, 255, 0.18);
}

:deep(.pagination .el-pagination button) {
  background: rgba(148, 163, 184, 0.08) !important;
  border: 1px solid rgba(91, 140, 255, 0.15) !important;
  color: #cbd5e1 !important;
  border-radius: 8px !important;
}

:deep(.pagination .el-pagination .el-input__wrapper) {
  background: rgba(148, 163, 184, 0.08) !important;
  border: 1px solid rgba(91, 140, 255, 0.15) !important;
  box-shadow: none !important;
  border-radius: 8px !important;
}

:deep(.pagination .el-pagination .el-input__inner) {
  color: #e2e8f0 !important;
}

:deep(.pagination .el-pagination__total,
      .pagination .el-pagination__jump) {
  color: #64748b !important;
}

/* 弹窗 */
:deep(.sci-dialog .el-dialog) {
  background: #151c2c !important;
  border: 1px solid rgba(91, 140, 255, 0.2) !important;
  border-radius: 20px !important;
  box-shadow: 0 0 30px rgba(91, 140, 255, 0.09) !important;
}

:deep(.sci-dialog .el-dialog__header) {
  border-bottom: 1px solid rgba(148, 163, 184, 0.1) !important;
  margin-right: 0 !important;
  padding: 20px 26px !important;
}

:deep(.sci-dialog .el-dialog__title) {
  color: #f1f5f9 !important;
  font-weight: 700;
  letter-spacing: 1px;
  font-size: 17px;
}

:deep(.sci-dialog .el-dialog__headerbtn .el-dialog__close) {
  color: #64748b !important;
}

:deep(.sci-dialog .el-dialog__headerbtn:hover .el-dialog__close) {
  color: #5b8cff !important;
}

:deep(.sci-dialog .el-dialog__body) {
  color: #e2e8f0 !important;
  padding: 26px !important;
}

:deep(.sci-dialog .el-dialog__footer) {
  border-top: 1px solid rgba(148, 163, 184, 0.1) !important;
  padding: 16px 26px !important;
}

/* 弹窗输入框 */
:deep(.sci-input .el-input__wrapper) {
  background: rgba(0, 0, 0, 0.25) !important;
  border: 1px solid rgba(91, 140, 255, 0.2) !important;
  box-shadow: 0 0 0 1px rgba(148, 163, 184, 0.1) inset !important;
  border-radius: 12px !important;
  transition: all 0.3s ease !important;
}

:deep(.sci-input .el-input__wrapper:hover) {
  border-color: rgba(91, 140, 255, 0.3) !important;
}

:deep(.sci-input .el-input__wrapper.is-focus) {
  border-color: rgba(91, 140, 255, 0.5) !important;
  box-shadow: 0 0 0 1px rgba(91, 140, 255, 0.2) inset, 0 0 15px rgba(148, 163, 184, 0.1) !important;
}

:deep(.sci-input .el-input__inner) {
  color: #f1f5f9 !important;
}

:deep(.sci-input .el-input__inner::placeholder) {
  color: #475569 !important;
}

/* 弹窗文本域 */
:deep(.sci-textarea .el-textarea__inner) {
  background: rgba(0, 0, 0, 0.25) !important;
  border: 1px solid rgba(91, 140, 255, 0.2) !important;
  box-shadow: 0 0 0 1px rgba(148, 163, 184, 0.1) inset !important;
  border-radius: 12px !important;
  color: #f1f5f9 !important;
  transition: all 0.3s ease !important;
}

:deep(.sci-textarea .el-textarea__inner:hover) {
  border-color: rgba(91, 140, 255, 0.3) !important;
}

:deep(.sci-textarea .el-textarea__inner:focus) {
  border-color: rgba(91, 140, 255, 0.5) !important;
  box-shadow: 0 0 0 1px rgba(91, 140, 255, 0.2) inset, 0 0 15px rgba(148, 163, 184, 0.1) !important;
}

:deep(.sci-textarea .el-textarea__inner::placeholder) {
  color: #475569 !important;
}

/* 描述列表 */
:deep(.sci-descriptions .el-descriptions__body) {
  background: transparent !important;
}

:deep(.sci-descriptions .el-descriptions__cell) {
  background: rgba(148, 163, 184, 0.05) !important;
  border: 1px solid rgba(148, 163, 184, 0.1) !important;
  color: #e2e8f0 !important;
}

:deep(.sci-descriptions .el-descriptions__label) {
  background: rgba(148, 163, 184, 0.08) !important;
  color: #5b8cff !important;
  font-weight: 500;
}

.json-preview {
  margin: 0;
  padding: 12px;
  border-radius: 10px;
  background: rgba(0, 0, 0, 0.25);
  color: #e2e8f0;
  font-family: 'Consolas', 'Monaco', monospace;
  font-size: 12px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-all;
  max-height: 320px;
  overflow-y: auto;
}

/* 媒体预览 */
.media-preview {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.preview-image {
  max-width: 100%;
  max-height: 320px;
  border-radius: 12px;
  overflow: hidden;
  background: rgba(0, 0, 0, 0.25);
}

.preview-image :deep(.el-image__inner) {
  max-height: 320px;
  object-fit: contain;
}

.preview-video {
  width: 100%;
  max-height: 320px;
  border-radius: 12px;
  background: rgba(0, 0, 0, 0.25);
}

.media-meta {
  font-size: 12px;
  color: #64748b;
}

/* 文件预览 */
.file-preview {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 16px;
  border-radius: 12px;
  background: rgba(0, 0, 0, 0.25);
}

.file-icon {
  font-size: 40px;
  color: #5b8cff;
}

.file-info {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.file-name {
  font-size: 14px;
  color: #f1f5f9;
  word-break: break-all;
}

.file-link {
  font-size: 13px;
}

/* 文本/链接预览 */
.text-preview {
  padding: 12px;
  border-radius: 10px;
  background: rgba(0, 0, 0, 0.25);
  color: #e2e8f0;
  font-size: 13px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-all;
  max-height: 320px;
  overflow-y: auto;
}

.link-preview {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.link-title {
  font-size: 14px;
  font-weight: 600;
  color: #f1f5f9;
}

.link-desc {
  font-size: 12px;
  color: #94a3b8;
}

/* 表单标签 */
:deep(.el-form-item__label) {
  color: #cbd5e1 !important;
}

/* 响应式 */
@media (max-width: 768px) {
  .page-header {
    flex-direction: column;
    align-items: flex-start;
    gap: 16px;
  }
  .action-btns {
    gap: 4px;
  }
}
</style>