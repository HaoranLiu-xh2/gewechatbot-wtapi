<template>
  <div class="keyword-reply-container">
    <!-- 顶部操作栏 -->
    <div class="page-header">
      <div class="header-title">
        <el-icon class="title-icon"><Cpu /></el-icon>
        <div class="title-text">
          <h2>关键字回复</h2>
          <p>根据好友发送消息中的关键字自动回复预设内容，支持文本与素材库素材</p>
        </div>
      </div>
      <div class="header-actions">
        <el-button type="primary" class="create-btn" @click="openCreateDialog">
          <el-icon><Plus /></el-icon>
          <span>新建任务</span>
        </el-button>
      </div>
    </div>

    <!-- 任务列表 -->
    <div class="task-section">
      <div class="section-toolbar">
        <div class="section-header">
          <el-icon><List /></el-icon>
          <span>任务列表</span>
        </div>
        <el-input
          v-model="searchKeyword"
          placeholder="搜索任务名称或关键字"
          clearable
          class="search-input"
          @keyup.enter="loadTaskList"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
      </div>

      <el-table
        :data="taskList"
        v-loading="loading"
        class="sci-table"
        row-class-name="sci-table-row"
      >
        <el-table-column prop="name" label="任务名称" min-width="160">
          <template #default="{ row }">
            <span class="task-name">{{ row.name }}</span>
          </template>
        </el-table-column>
        <el-table-column label="微信账号" min-width="160">
          <template #default="{ row }">
            <div class="account-name">{{ getAccountDisplayName(row.appId) }}</div>
            <div v-if="getAccountDisplayName(row.appId) !== row.appId" class="account-id text-mono">
              {{ row.appId }}
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="keyword" label="关键字" min-width="120">
          <template #default="{ row }">
            <el-tag size="small" effect="dark" type="warning">{{ row.keyword }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="matchType" label="匹配方式" width="100">
          <template #default="{ row }">
            <span>{{ row.matchType === 2 ? '精确匹配' : '包含匹配' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="msgType" label="回复类型" width="100">
          <template #default="{ row }">
            <el-tag size="small" :color="materialTypeColor(row.msgType)" effect="dark" class="type-tag">
              {{ materialTypeMap[row.msgType] || '未知' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              :active-value="1"
              :inactive-value="0"
              @change="(val) => handleToggle(row, val)"
            />
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" min-width="160">
          <template #default="{ row }">
            <span class="text-dim">{{ row.createTime || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right" align="center">
          <template #default="{ row }">
            <div class="action-btns">
              <el-button link class="action-btn action-record" @click="showDetail(row)">
                详情
              </el-button>
              <el-button link class="action-btn action-pause" @click="openEditDialog(row)">
                编辑
              </el-button>
              <el-button link class="action-btn action-delete" @click="handleDelete(row)">
                删除
              </el-button>
            </div>
          </template>
        </el-table-column>
        <template #empty>
          <div class="empty-state">
            <el-icon size="48"><Cpu /></el-icon>
            <p>暂无关键字回复任务</p>
          </div>
        </template>
      </el-table>

      <!-- 分页 -->
      <div class="pagination-wrapper">
        <el-pagination
          v-model:current-page="pageNum"
          v-model:page-size="pageSize"
          :page-sizes="[10, 20, 50]"
          :total="total"
          layout="total, sizes, prev, pager, next"
          background
          @size-change="loadTaskList"
          @current-change="loadTaskList"
        />
      </div>
    </div>

    <!-- 新建/编辑任务弹窗 -->
    <el-dialog
      v-model="createDialogVisible"
      :title="isEdit ? '编辑关键字回复任务' : '新建关键字回复任务'"
      width="680px"
      :close-on-click-modal="false"
      class="sci-dialog create-task-dialog"
      destroy-on-close
    >
      <div class="create-task-form">
        <el-form :model="createForm" :rules="createRules" ref="createFormRef" label-width="90px">
          <!-- 基础设置 -->
          <div class="form-section compact">
            <div class="section-title">
              <el-icon><Setting /></el-icon>
              <span>基础设置</span>
            </div>
            <div class="section-body">
              <el-form-item label="任务名称" prop="name">
                <el-input v-model="createForm.name" placeholder="请输入任务名称" clearable />
              </el-form-item>
              <el-form-item label="微信账号" prop="appId">
                <el-select
                  v-model="createForm.appId"
                  placeholder="请选择微信账号"
                  class="full-select"
                >
                  <el-option
                    v-for="item in accountList"
                    :key="item.appId"
                    :label="`${item.nickName || item.wxid || item.appId} (${item.appId})`"
                    :value="item.appId"
                  />
                </el-select>
              </el-form-item>
              <el-form-item label="关键字" prop="keyword">
                <el-input v-model="createForm.keyword" placeholder="请输入触发关键字" clearable />
              </el-form-item>
              <el-form-item label="匹配方式" prop="matchType">
                <el-radio-group v-model="createForm.matchType">
                  <el-radio-button :value="1">包含匹配</el-radio-button>
                  <el-radio-button :value="2">精确匹配</el-radio-button>
                </el-radio-group>
              </el-form-item>
              <el-form-item label="任务状态" prop="status">
                <el-radio-group v-model="createForm.status">
                  <el-radio-button :value="1">开启</el-radio-button>
                  <el-radio-button :value="0">关闭</el-radio-button>
                </el-radio-group>
              </el-form-item>
            </div>
          </div>

          <!-- 回复内容 -->
          <div class="form-section compact">
            <div class="section-title">
              <el-icon><ChatDotRound /></el-icon>
              <span>回复内容</span>
            </div>
            <div class="section-body">
              <el-form-item prop="content">
                <div class="content-wrapper">
                  <el-input
                    v-model="createForm.content"
                    type="textarea"
                    :rows="4"
                    :placeholder="createForm.materialId ? '已选择素材，可直接修改或清空后重新选择' : '请输入自动回复的文本内容，或点击下方按钮选择素材库素材'"
                    show-word-limit
                    maxlength="2000"
                  />
                  <div class="content-actions">
                    <el-button type="primary" plain @click="openMaterialSelector">
                      <el-icon><PictureRounded /></el-icon>
                      <span>{{ createForm.materialId ? '更换素材' : '选择素材' }}</span>
                    </el-button>
                    <el-tag v-if="selectedMaterial.name" size="small" effect="dark" class="material-tag">
                      已选：{{ selectedMaterial.name }}
                    </el-tag>
                    <el-button v-if="createForm.materialId" type="danger" link @click="clearMaterial">
                      <el-icon><CircleClose /></el-icon>
                      <span>清除素材</span>
                    </el-button>
                  </div>
                  <!-- 回复内容预览 -->
                  <div v-if="hasMessageContent" class="content-preview-box">
                    <div class="preview-label">
                      <el-icon><View /></el-icon>
                      <span>回复预览</span>
                    </div>
                    <div class="preview-body">
                      <!-- 图片 -->
                      <div v-if="messagePreviewType === 1" class="preview-media">
                        <el-image :src="messagePreviewUrl" fit="contain" class="preview-img" />
                      </div>
                      <!-- 视频 -->
                      <div v-else-if="messagePreviewType === 4" class="preview-media">
                        <video :src="messagePreviewUrl" :poster="messagePreviewThumbUrl" controls class="preview-video-player" />
                        <div v-if="messagePreviewVideoDuration" class="preview-meta">时长：{{ messagePreviewVideoDuration }} 秒</div>
                      </div>
                      <!-- 文件 -->
                      <div v-else-if="messagePreviewType === 6" class="preview-file">
                        <el-icon class="preview-file-icon"><Document /></el-icon>
                        <div class="preview-file-info">
                          <div class="preview-file-name">{{ messagePreviewFileName || selectedMaterial.name || '文件' }}</div>
                          <el-link type="primary" :href="messagePreviewUrl" target="_blank">下载 / 预览</el-link>
                        </div>
                      </div>
                      <!-- 文本 / 链接 -->
                      <div v-else-if="messagePreviewType === 2 || messagePreviewType === 5" class="preview-text">
                        {{ messagePreviewText }}
                      </div>
                      <!-- 默认 -->
                      <div v-else class="preview-text">
                        {{ createForm.content }}
                      </div>
                    </div>
                  </div>
                </div>
              </el-form-item>
            </div>
          </div>
        </el-form>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="createDialogVisible = false">取消</el-button>
          <el-button type="primary" :loading="createLoading" @click="handleSubmit">确定</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 素材选择弹窗 -->
    <el-dialog
      v-model="materialDialogVisible"
      title="选择素材"
      width="720px"
      :close-on-click-modal="false"
      class="sci-dialog material-selector-dialog"
      destroy-on-close
    >
      <div class="material-selector">
        <div class="selector-toolbar">
          <el-select
            v-model="materialType"
            placeholder="全部类型"
            clearable
            class="type-filter"
            @change="loadMaterials"
          >
            <el-option
              v-for="item in materialTypeOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
          <el-input
            v-model="materialKeyword"
            placeholder="搜索素材名称"
            clearable
            class="material-search"
            @keyup.enter="loadMaterials"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
        </div>
        <el-table
          :data="materialList"
          v-loading="materialLoading"
          class="sci-table"
          highlight-current-row
          @current-change="handleMaterialSelect"
        >
          <el-table-column width="60" align="center">
            <template #default="{ row }">
              <el-radio :model-value="selectedMaterialId" :label="row.id" @click.stop>&nbsp;</el-radio>
            </template>
          </el-table-column>
          <el-table-column prop="name" label="素材名称" min-width="180">
            <template #default="{ row }">
              <span class="material-name">{{ row.name }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="type" label="类型" width="90">
            <template #default="{ row }">
              <el-tag size="small" :color="materialTypeColor(row.type)" effect="dark" class="type-tag">
                {{ materialTypeMap[row.type] || '未知' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="content" label="预览" min-width="240" show-overflow-tooltip>
            <template #default="{ row }">
              <span class="text-dim">{{ formatMaterialPreview(row) }}</span>
            </template>
          </el-table-column>
          <template #empty>
            <div class="empty-state small">
              <p>暂无素材</p>
            </div>
          </template>
        </el-table>
        <div class="pagination-wrapper">
          <el-pagination
            v-model:current-page="materialPageNum"
            v-model:page-size="materialPageSize"
            :page-sizes="[10, 20, 50]"
            :total="materialTotal"
            layout="total, prev, pager, next"
            background
            @size-change="loadMaterials"
            @current-change="loadMaterials"
          />
        </div>
      </div>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="materialDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="confirmMaterial">确定</el-button>
        </div>
      </template>
    </el-dialog>

    <!-- 详情抽屉 -->
    <el-drawer
      v-model="detailDrawerVisible"
      title="任务详情"
      size="480px"
      class="detail-drawer"
      destroy-on-close
    >
      <div v-if="currentTask" class="detail-content">
        <div class="detail-item">
          <span class="detail-label">任务名称</span>
          <span class="detail-value">{{ currentTask.name }}</span>
        </div>
        <div class="detail-item">
          <span class="detail-label">微信账号</span>
          <div class="detail-value">
            <div class="account-name">{{ currentTaskAccountName }}</div>
            <div v-if="currentTaskAccount?.nickName || currentTaskAccount?.wxid" class="account-id text-mono">
              {{ currentTask.appId }}
            </div>
          </div>
        </div>
        <div class="detail-item">
          <span class="detail-label">关键字</span>
          <el-tag size="small" effect="dark" type="warning">{{ currentTask.keyword }}</el-tag>
        </div>
        <div class="detail-item">
          <span class="detail-label">匹配方式</span>
          <span class="detail-value">{{ currentTask.matchType === 2 ? '精确匹配' : '包含匹配' }}</span>
        </div>
        <div class="detail-item">
          <span class="detail-label">任务状态</span>
          <el-tag size="small" :type="currentTask.status === 1 ? 'success' : 'info'" effect="dark">
            {{ currentTask.status === 1 ? '开启' : '关闭' }}
          </el-tag>
        </div>
        <div class="detail-item">
          <span class="detail-label">回复类型</span>
          <el-tag size="small" :color="materialTypeColor(currentTask.msgType)" effect="dark" class="type-tag">
            {{ materialTypeMap[currentTask.msgType] || '未知' }}
          </el-tag>
        </div>
        <div class="detail-item block">
          <span class="detail-label">回复内容</span>
          <div class="detail-preview-box">
            <!-- 文本 -->
            <div v-if="currentTask.msgType === 1" class="preview-text">
              {{ parseTextContent(currentTask.content) }}
            </div>
            <!-- 图片 -->
            <div v-else-if="currentTask.msgType === 2" class="preview-media">
              <el-image :src="getMaterialPreviewUrl(currentTask.content)" fit="contain" class="preview-img" />
            </div>
            <!-- 小程序 -->
            <div v-else-if="currentTask.msgType === 3" class="preview-text">
              {{ formatMaterialContent(currentTask.content) }}
            </div>
            <!-- 视频 -->
            <div v-else-if="currentTask.msgType === 4" class="preview-media">
              <video :src="getMaterialPreviewUrl(currentTask.content)" :poster="getMaterialPreviewThumbUrl(currentTask.content)" controls class="preview-video-player" />
            </div>
            <!-- 链接 -->
            <div v-else-if="currentTask.msgType === 5" class="preview-text">
              {{ parseLinkContent(currentTask.content) }}
            </div>
            <!-- 文件 -->
            <div v-else-if="currentTask.msgType === 6" class="preview-file">
              <el-icon class="preview-file-icon"><Document /></el-icon>
              <div class="preview-file-info">
                <div class="preview-file-name">{{ getMaterialPreviewFileName(currentTask.content) || '文件' }}</div>
                <el-link type="primary" :href="getMaterialPreviewUrl(currentTask.content)" target="_blank">下载 / 预览</el-link>
              </div>
            </div>
            <div v-else class="preview-text">
              {{ formatMaterialContent(currentTask.content) }}
            </div>
          </div>
        </div>
        <div class="detail-item">
          <span class="detail-label">创建时间</span>
          <span class="detail-value text-dim">{{ currentTask.createTime || '-' }}</span>
        </div>
        <div class="detail-item">
          <span class="detail-label">更新时间</span>
          <span class="detail-value text-dim">{{ currentTask.updateTime || '-' }}</span>
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createKeywordReplyTask,
  updateKeywordReplyTask,
  pageKeywordReplyTasks,
  getKeywordReplyTaskDetail,
  toggleKeywordReplyTask,
  deleteKeywordReplyTask
} from '@/api/keywordReplyTask'
import { listAccounts } from '@/api/wx'
import { pageList as pageMaterials, getById as getMaterialById } from '@/api/material'

// 任务列表
const taskList = ref([])
const loading = ref(false)
const searchKeyword = ref('')
const pageNum = ref(1)
const pageSize = ref(10)
const total = ref(0)

// 新建/编辑弹窗
const createDialogVisible = ref(false)
const createLoading = ref(false)
const createFormRef = ref()
const isEdit = ref(false)
const editTaskId = ref(null)
const createForm = reactive({
  name: '',
  appId: '',
  keyword: '',
  matchType: 1,
  content: '',
  materialId: null,
  status: 1
})

const createRules = {
  name: [{ required: true, message: '请输入任务名称', trigger: 'blur' }],
  appId: [{ required: true, message: '请选择微信账号', trigger: 'change' }],
  keyword: [{ required: true, message: '请输入触发关键字', trigger: 'blur' }],
  matchType: [{ required: true, message: '请选择匹配方式', trigger: 'change' }],
  status: [{ required: true, message: '请选择任务状态', trigger: 'change' }],
  content: [
    {
      validator: (rule, value, callback) => {
        if (!value && !createForm.materialId) {
          callback(new Error('请输入回复内容或选择素材'))
        } else {
          callback()
        }
      },
      trigger: 'blur'
    }
  ]
}

// 账号列表
const accountList = ref([])

// 素材选择
const materialDialogVisible = ref(false)
const materialKeyword = ref('')
const materialType = ref(null)
const materialList = ref([])
const materialLoading = ref(false)
const materialPageNum = ref(1)
const materialPageSize = ref(10)
const materialTotal = ref(0)
const selectedMaterialId = ref(null)
const selectedMaterial = reactive({
  id: null,
  name: '',
  type: null,
  content: ''
})

const materialTypeOptions = [
  { value: 1, label: '文本' },
  { value: 2, label: '图片' },
  { value: 3, label: '小程序' },
  { value: 4, label: '视频' },
  { value: 5, label: '链接' },
  { value: 6, label: '文件' }
]

const materialTypeMap = {
  1: '文本',
  2: '图片',
  3: '小程序',
  4: '视频',
  5: '链接',
  6: '文件'
}

const materialTypeColors = {
  1: '#67c23a',
  2: '#5b8cff',
  3: '#a855f7',
  4: '#f59e0b',
  5: '#409eff',
  6: '#f56c6c'
}

const materialTypeColor = (type) => materialTypeColors[type] || '#909399'

// 根据 appId 获取微信账号展示名称：优先昵称，其次 wxid，兜底 appId
const getAccountDisplayName = (appId) => {
  const account = accountList.value.find((item) => item.appId === appId)
  if (!account) return appId || '-'
  return account.nickName || account.wxid || account.appId || '-'
}

// 详情抽屉
const detailDrawerVisible = ref(false)
const currentTask = ref(null)

// 当前详情对应的微信账号信息
const currentTaskAccount = computed(() => {
  if (!currentTask.value?.appId) return null
  return accountList.value.find((item) => item.appId === currentTask.value.appId)
})

// 详情中微信账号展示：优先昵称，其次 wxid，兜底 appId
const currentTaskAccountName = computed(() => {
  const account = currentTaskAccount.value
  if (!account) return currentTask.value?.appId || '-'
  return account.nickName || account.wxid || account.appId || '-'
})

const formatMaterialPreview = (row) => {
  if (!row.content) return '-'
  try {
    const obj = JSON.parse(row.content)
    if (typeof obj === 'string') return obj
    if (obj.fileName && obj.url) return `${obj.fileName} · ${obj.url}`
    if (obj.fileName) return obj.fileName
    if (obj.text) return obj.text
    if (obj.url) return obj.url
    if (obj.title) return obj.title
    return JSON.stringify(obj)
  } catch (e) {
    return row.content
  }
}

const parseMaterialContent = (content) => {
  if (!content) return {}
  try {
    return JSON.parse(content)
  } catch (e) {
    return { text: content }
  }
}

const getMaterialPreviewUrl = (content) => {
  const obj = parseMaterialContent(content)
  return obj.imgUrl || obj.imageUrl || obj.videoUrl || obj.fileUrl || obj.url || ''
}

const getMaterialPreviewThumbUrl = (content) => {
  const obj = parseMaterialContent(content)
  return obj.thumbUrl || ''
}

const getMaterialPreviewFileName = (content) => {
  const obj = parseMaterialContent(content)
  return obj.fileName || ''
}

const parseTextContent = (content) => {
  const obj = parseMaterialContent(content)
  return obj.text || content
}

const parseLinkContent = (content) => {
  const obj = parseMaterialContent(content)
  if (!obj) return content
  const parts = []
  if (obj.title) parts.push(obj.title)
  if (obj.desc || obj.description) parts.push(obj.desc || obj.description)
  if (obj.url) parts.push(obj.url)
  return parts.length > 0 ? parts.join('\n') : content
}

const formatMaterialContent = (content) => {
  try {
    return JSON.stringify(JSON.parse(content), null, 2)
  } catch (e) {
    return content
  }
}

// 是否有可预览的消息内容
const hasMessageContent = computed(() => {
  return !!(createForm.content || selectedMaterial.content)
})

/**
 * 将后端素材类型映射为前端预览显示类型
 * 后端：1-文本，2-图片，3-小程序，4-视频，5-链接，6-文件
 * 预览：1-图片，2-文本，4-视频，5-链接，6-文件
 */
const mapBackendTypeToPreviewType = (backendType) => {
  const map = {
    1: 2, // 文本 -> 文本
    2: 1, // 图片 -> 图片
    3: 2, // 小程序 -> 文本（JSON 格式化）
    4: 4, // 视频 -> 视频
    5: 5, // 链接 -> 链接
    6: 6  // 文件 -> 文件
  }
  return map[backendType] || 0
}

// 消息预览类型：优先以素材类型为准
const messagePreviewType = computed(() => {
  if (selectedMaterial.type) {
    return mapBackendTypeToPreviewType(selectedMaterial.type)
  }
  if (createForm.content) {
    try {
      const obj = JSON.parse(createForm.content)
      if (obj.imgUrl || obj.imageUrl) return 1
      if (obj.videoUrl) return 4
      if (obj.fileUrl) return 6
      if (obj.text) return 2
      if (obj.title || obj.url) return 5
    } catch (e) {
      return 2
    }
  }
  return 0
})

// 解析当前预览内容
const previewContentObj = computed(() => {
  const raw = selectedMaterial.content || createForm.content
  if (!raw) return {}
  try {
    return JSON.parse(raw)
  } catch (e) {
    return { text: raw }
  }
})

const messagePreviewUrl = computed(() => {
  const obj = previewContentObj.value
  return obj.imgUrl || obj.imageUrl || obj.videoUrl || obj.fileUrl || obj.url || ''
})

const messagePreviewThumbUrl = computed(() => {
  return previewContentObj.value.thumbUrl || ''
})

const messagePreviewVideoDuration = computed(() => {
  return previewContentObj.value.videoDuration || 0
})

const messagePreviewFileName = computed(() => {
  return previewContentObj.value.fileName || ''
})

const messagePreviewText = computed(() => {
  const obj = previewContentObj.value
  if (obj.text) return obj.text
  if (obj.title) {
    const parts = [obj.title]
    if (obj.desc || obj.description) parts.push(obj.desc || obj.description)
    if (obj.url) parts.push(obj.url)
    return parts.join('\n')
  }
  return obj.url || createForm.content
})

// 加载账号列表
const loadAccountList = async () => {
  try {
    const res = await listAccounts()
    accountList.value = res.data || []
  } catch (error) {
    console.error(error)
  }
}

// 打开素材选择器
const openMaterialSelector = () => {
  materialDialogVisible.value = true
  materialKeyword.value = ''
  materialType.value = null
  materialPageNum.value = 1
  selectedMaterialId.value = createForm.materialId
  loadMaterials()
}

// 加载素材列表
const loadMaterials = async () => {
  materialLoading.value = true
  try {
    const res = await pageMaterials({
      pageNum: materialPageNum.value,
      pageSize: materialPageSize.value,
      keyword: materialKeyword.value,
      type: materialType.value
    })
    const data = res.data || {}
    materialList.value = data.list || []
    materialTotal.value = data.total || 0
  } catch (error) {
    console.error(error)
  } finally {
    materialLoading.value = false
  }
}

// 表格行点击选择素材
const handleMaterialSelect = (row) => {
  if (row) {
    selectedMaterialId.value = row.id
  }
}

// 确认选择素材
const confirmMaterial = () => {
  const row = materialList.value.find((item) => item.id === selectedMaterialId.value)
  if (!row) {
    ElMessage.warning('请先选择一个素材')
    return
  }
  createForm.materialId = row.id
  selectedMaterial.id = row.id
  selectedMaterial.name = row.name
  selectedMaterial.type = row.type
  selectedMaterial.content = row.content
  // 文本/链接类型默认将预览内容回填到 content 输入框，方便用户二次编辑
  createForm.content = formatMaterialPreview(row)
  materialDialogVisible.value = false
  createFormRef.value?.validateField('content')
}

// 清除已选素材
const clearMaterial = () => {
  createForm.materialId = null
  selectedMaterial.id = null
  selectedMaterial.name = ''
  selectedMaterial.type = null
  selectedMaterial.content = ''
  createFormRef.value?.validateField('content')
}

// 加载任务列表
const loadTaskList = async () => {
  loading.value = true
  try {
    const res = await pageKeywordReplyTasks({
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      keyword: searchKeyword.value
    })
    const data = res.data || {}
    taskList.value = data.list || []
    total.value = data.total || 0
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}

// 打开创建弹窗
const openCreateDialog = () => {
  isEdit.value = false
  editTaskId.value = null
  resetCreateForm()
  createDialogVisible.value = true
}

// 打开编辑弹窗
const openEditDialog = async (row) => {
  isEdit.value = true
  editTaskId.value = row.id
  resetCreateForm()
  try {
    const res = await getKeywordReplyTaskDetail(row.id)
    const data = res.data || {}
    createForm.name = data.name || ''
    createForm.appId = data.appId || ''
    createForm.keyword = data.keyword || ''
    createForm.matchType = data.matchType ?? 1
    createForm.status = data.status ?? 1
    createForm.content = data.content || ''
    createForm.materialId = data.materialId || null
    if (data.materialId) {
      selectedMaterial.id = data.materialId
      selectedMaterial.type = data.msgType
      selectedMaterial.content = data.content
      // 异步获取素材名称，失败时使用素材内容预览作为兜底名称
      try {
        const materialRes = await getMaterialById(data.materialId)
        const materialData = materialRes.data || {}
        selectedMaterial.name = materialData.name || formatMaterialPreview(materialData) || '已选素材'
      } catch (e) {
        selectedMaterial.name = formatMaterialPreview({ content: data.content }) || '已选素材'
      }
    }
    createDialogVisible.value = true
  } catch (error) {
    console.error(error)
  }
}

const resetCreateForm = () => {
  createForm.name = ''
  createForm.appId = ''
  createForm.keyword = ''
  createForm.matchType = 1
  createForm.content = ''
  createForm.materialId = null
  createForm.status = 1
  selectedMaterial.id = null
  selectedMaterial.name = ''
  selectedMaterial.type = null
  selectedMaterial.content = ''
  nextTick(() => {
    createFormRef.value?.clearValidate()
  })
}

// 提交任务
const handleSubmit = () => {
  createFormRef.value.validate(async (valid) => {
    if (!valid) return
    createLoading.value = true
    try {
      const params = {
        name: createForm.name,
        appId: createForm.appId,
        keyword: createForm.keyword,
        matchType: createForm.matchType,
        content: createForm.content,
        materialId: createForm.materialId,
        status: createForm.status
      }
      if (isEdit.value) {
        await updateKeywordReplyTask(editTaskId.value, params)
        ElMessage.success('任务编辑成功')
      } else {
        await createKeywordReplyTask(params)
        ElMessage.success('任务创建成功')
      }
      createDialogVisible.value = false
      loadTaskList()
    } catch (error) {
      console.error(error)
    } finally {
      createLoading.value = false
    }
  })
}

// 切换状态
const handleToggle = async (row, status) => {
  try {
    await toggleKeywordReplyTask(row.id, status)
    ElMessage.success(status === 1 ? '任务已开启' : '任务已关闭')
    loadTaskList()
  } catch (error) {
    console.error(error)
    row.status = status === 1 ? 0 : 1
  }
}

// 删除任务
const handleDelete = (row) => {
  ElMessageBox.confirm(`确定要删除任务「${row.name}」吗？删除后不可恢复。`, '系统提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'danger'
  }).then(async () => {
    try {
      await deleteKeywordReplyTask(row.id)
      ElMessage.success('删除成功')
      loadTaskList()
    } catch (error) {
      console.error(error)
    }
  })
}

// 查看详情
const showDetail = async (row) => {
  try {
    const res = await getKeywordReplyTaskDetail(row.id)
    currentTask.value = res.data || null
    detailDrawerVisible.value = true
  } catch (error) {
    console.error(error)
  }
}

onMounted(() => {
  loadAccountList()
  loadTaskList()
})
</script>

<style lang="scss" scoped>
.keyword-reply-container {
  padding-bottom: 20px;
}

.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24px;
  padding: 24px;
  border-radius: 20px;
  background: rgba(21, 28, 44, 0.9);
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
  border-radius: 12px;
  background: linear-gradient(135deg, #f59e0b, #ef4444);
  display: flex;
  align-items: center;
  justify-content: center;
  color: #f1f5f9;
  font-size: 24px;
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

.create-btn {
  background: linear-gradient(135deg, #f59e0b, #ef4444);
  border: none;
  box-shadow: 0 4px 12px rgba(239, 68, 68, 0.2);
}

.create-btn:hover {
  background: linear-gradient(135deg, #f97316, #dc2626);
  box-shadow: 0 6px 15px rgba(239, 68, 68, 0.25);
}

.task-section {
  border-radius: 20px;
  background: rgba(21, 28, 44, 0.8);
  backdrop-filter: blur(20px);
  border: 1px solid rgba(148, 163, 184, 0.1);
  padding: 24px;
}

.section-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20px;
}

.section-header {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #f1f5f9;
  font-size: 16px;
  font-weight: 600;
}

.search-input {
  width: 280px;
}

.task-name {
  color: #f1f5f9;
  font-weight: 500;
}

.text-mono {
  font-family: 'Courier New', monospace;
  color: #94a3b8;
}

.text-dim {
  color: #94a3b8;
}

.type-tag {
  color: #fff;
  border: none;
}

.action-btns {
  display: flex;
  justify-content: center;
  gap: 4px;
}

.action-btn {
  font-size: 13px;
}

.action-record {
  color: #5b8cff;
}

.action-pause {
  color: #f59e0b;
}

.action-delete {
  color: #ef4444;
}

.pagination-wrapper {
  display: flex;
  justify-content: flex-end;
  margin-top: 20px;
}

.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 40px 0;
  color: #64748b;
}

.empty-state.small {
  padding: 20px 0;
}

.empty-state p {
  margin-top: 12px;
  font-size: 14px;
}

.create-task-form {
  max-height: 60vh;
  overflow-y: auto;
  padding-right: 8px;
}

.form-section {
  margin-bottom: 24px;
}

.form-section.compact {
  margin-bottom: 16px;
}

.section-title {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #f1f5f9;
  font-size: 15px;
  font-weight: 600;
  margin-bottom: 14px;
}

.section-body {
  padding: 16px;
  border-radius: 12px;
  background: rgba(15, 23, 42, 0.5);
  border: 1px solid rgba(148, 163, 184, 0.1);
}

.full-select {
  width: 100%;
}

.content-wrapper {
  width: 100%;
}

.content-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 12px;
  flex-wrap: wrap;
}

.material-tag {
  background: rgba(91, 140, 255, 0.2);
  border: 1px solid rgba(91, 140, 255, 0.3);
  color: #5b8cff;
}

.content-preview-box {
  margin-top: 16px;
  border-radius: 12px;
  background: rgba(15, 23, 42, 0.6);
  border: 1px solid rgba(91, 140, 255, 0.15);
  overflow: hidden;
}

.preview-label {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 10px 14px;
  background: rgba(91, 140, 255, 0.1);
  color: #5b8cff;
  font-size: 13px;
  font-weight: 500;
}

.preview-body {
  padding: 14px;
}

.preview-media {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.preview-img {
  max-width: 100%;
  max-height: 200px;
  border-radius: 8px;
}

.preview-video-player {
  max-width: 100%;
  max-height: 220px;
  border-radius: 8px;
}

.preview-meta {
  margin-top: 8px;
  color: #94a3b8;
  font-size: 12px;
}

.preview-file {
  display: flex;
  align-items: center;
  gap: 14px;
}

.preview-file-icon {
  font-size: 40px;
  color: #f59e0b;
}

.preview-file-name {
  color: #f1f5f9;
  font-size: 14px;
  margin-bottom: 4px;
}

.preview-text {
  color: #f1f5f9;
  font-size: 14px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-word;
}

.material-selector {
  .selector-toolbar {
    display: flex;
    gap: 12px;
    margin-bottom: 16px;
  }
  .type-filter {
    width: 140px;
  }
  .material-search {
    flex: 1;
  }
}

.detail-content {
  padding: 20px 24px;
  min-height: 100%;
  background: rgba(15, 23, 42, 0.98);
}

.detail-item {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 16px;
}

.detail-item.block {
  flex-direction: column;
  align-items: flex-start;
  gap: 10px;
}

.detail-label {
  width: 80px;
  flex-shrink: 0;
  color: #94a3b8;
  font-size: 14px;
}

.detail-value {
  color: #f1f5f9;
  font-size: 14px;
}

.account-name {
  color: #f1f5f9;
  font-weight: 600;
  font-size: 14px;
}

.account-id {
  margin-top: 4px;
  font-size: 12px;
  color: #64748b;
}

.detail-preview-box {
  width: 100%;
  padding: 14px;
  border-radius: 12px;
  background: rgba(30, 41, 59, 0.9);
  border: 1px solid rgba(148, 163, 184, 0.15);
}
</style>

<style>
/* 弹窗全局背景优化 - 科技暗色毛玻璃风格 */
.sci-dialog .el-dialog {
  background: linear-gradient(135deg, rgba(12, 20, 35, 0.98), rgba(21, 28, 44, 0.97)) !important;
  backdrop-filter: blur(24px) saturate(180%) !important;
  -webkit-backdrop-filter: blur(24px) saturate(180%) !important;
  border: 1px solid rgba(91, 140, 255, 0.2) !important;
  border-radius: 20px !important;
  box-shadow:
    0 0 0 1px rgba(91, 140, 255, 0.06) inset,
    0 25px 60px rgba(0, 0, 0, 0.55),
    0 0 40px rgba(91, 140, 255, 0.1) !important;
  overflow: hidden;
}

/* 弹窗顶部装饰光带 */
.sci-dialog .el-dialog::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  height: 1px;
  background: linear-gradient(90deg, transparent, rgba(91, 140, 255, 0.6), rgba(139, 92, 246, 0.4), transparent);
  pointer-events: none;
}

.sci-dialog .el-dialog__header {
  margin-right: 0 !important;
  padding: 20px 26px !important;
  background: linear-gradient(90deg, rgba(91, 140, 255, 0.08), transparent) !important;
  border-bottom: 1px solid rgba(148, 163, 184, 0.1) !important;
}

.sci-dialog .el-dialog__title {
  color: #f1f5f9 !important;
  font-weight: 700;
  letter-spacing: 1px;
  font-size: 17px;
  text-shadow: 0 0 12px rgba(91, 140, 255, 0.25);
}

.sci-dialog .el-dialog__headerbtn .el-dialog__close {
  color: #64748b !important;
  transition: all 0.25s ease;
}

.sci-dialog .el-dialog__headerbtn:hover .el-dialog__close {
  color: #5b8cff !important;
  transform: rotate(90deg);
}

.sci-dialog .el-dialog__body {
  color: #e2e8f0 !important;
  padding: 26px !important;
  background: radial-gradient(ellipse at top center, rgba(91, 140, 255, 0.04), transparent 60%);
}

.sci-dialog .el-dialog__footer {
  padding: 16px 26px !important;
  background: rgba(15, 23, 42, 0.5) !important;
  border-top: 1px solid rgba(148, 163, 184, 0.1) !important;
}

/* 新建/编辑弹窗表单区适配 */
.create-task-dialog .create-task-form {
  scrollbar-width: thin;
  scrollbar-color: rgba(91, 140, 255, 0.3) transparent;
}

.create-task-dialog .create-task-form::-webkit-scrollbar {
  width: 6px;
}

.create-task-dialog .create-task-form::-webkit-scrollbar-thumb {
  background: rgba(91, 140, 255, 0.3);
  border-radius: 3px;
}

/* 素材选择弹窗表格深色适配 */
.material-selector-dialog .el-table {
  background: transparent !important;
  --el-table-row-hover-bg-color: rgba(91, 140, 255, 0.08) !important;
}

.material-selector-dialog .el-table tr,
.material-selector-dialog .el-table th.el-table__cell {
  background: transparent !important;
}

.material-selector-dialog .el-table td.el-table__cell {
  background: transparent !important;
  border-bottom: 1px solid rgba(148, 163, 184, 0.08) !important;
}

.material-selector-dialog .el-table--enable-row-hover .el-table__body tr:hover > td.el-table__cell {
  background: rgba(91, 140, 255, 0.08) !important;
}

.material-selector-dialog .el-table__empty-block {
  background: transparent !important;
}

/* 抽屉默认会被 teleport 到 body，需要全局样式覆盖 */
.detail-drawer .el-drawer {
  background: linear-gradient(180deg, rgba(15, 23, 42, 0.98), rgba(12, 20, 35, 0.98)) !important;
  backdrop-filter: blur(24px) saturate(180%) !important;
  -webkit-backdrop-filter: blur(24px) saturate(180%) !important;
  border-left: 1px solid rgba(91, 140, 255, 0.18);
  box-shadow:
    -8px 0 40px rgba(0, 0, 0, 0.55),
    0 0 40px rgba(91, 140, 255, 0.08);
}

.detail-drawer .el-drawer::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  width: 1px;
  bottom: 0;
  background: linear-gradient(180deg, transparent, rgba(91, 140, 255, 0.5), rgba(139, 92, 246, 0.3), transparent);
  pointer-events: none;
}

.detail-drawer .el-drawer__header {
  margin-bottom: 0;
  padding: 20px 24px;
  color: #f1f5f9;
  font-size: 17px;
  font-weight: 600;
  background: linear-gradient(90deg, rgba(91, 140, 255, 0.08), transparent);
  border-bottom: 1px solid rgba(148, 163, 184, 0.1);
  text-shadow: 0 0 12px rgba(91, 140, 255, 0.25);
}

.detail-drawer .el-drawer__close-btn {
  color: #94a3b8;
  transition: all 0.25s ease;
}

.detail-drawer .el-drawer__close-btn:hover {
  color: #5b8cff;
  transform: rotate(90deg);
}

.detail-drawer .el-drawer__body {
  padding: 0;
  background: transparent;
}
</style>
