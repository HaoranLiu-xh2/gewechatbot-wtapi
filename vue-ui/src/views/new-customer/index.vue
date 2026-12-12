<template>
  <div class="new-customer-container">
    <!-- 顶部操作栏 -->
    <div class="page-header">
      <div class="header-title">
        <el-icon class="title-icon"><UserFilled /></el-icon>
        <div class="title-text">
          <h2>新客户应答</h2>
          <p>新好友添加后自动同意申请并发送欢迎消息，支持多条消息、变量替换与分时段生效</p>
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
          placeholder="搜索任务名称"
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
        <el-table-column label="消息间隔" width="100" align="center">
          <template #default="{ row }">
            <span class="text-dim">{{ row.intervalSeconds || 0 }}s</span>
          </template>
        </el-table-column>
        <el-table-column label="生效时段" min-width="140">
          <template #default="{ row }">
            <span class="text-dim">{{ formatEffectTime(row) }}</span>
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
        <el-table-column label="操作" width="240" fixed="right" align="center">
          <template #default="{ row }">
            <div class="action-btns">
              <el-button link class="action-btn action-record" @click="showRecords(row)">
                记录
              </el-button>
              <el-button link class="action-btn action-pause" @click="showDetail(row)">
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
            <el-icon size="48"><UserFilled /></el-icon>
            <p>暂无新客户应答任务</p>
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
      :title="isEdit ? '编辑新客户应答任务' : '新建新客户应答任务'"
      width="760px"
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
              <el-form-item label="任务状态" prop="status">
                <el-radio-group v-model="createForm.status">
                  <el-radio-button :value="1">开启</el-radio-button>
                  <el-radio-button :value="0">关闭</el-radio-button>
                </el-radio-group>
              </el-form-item>
            </div>
          </div>

          <!-- 生效时段 -->
          <div class="form-section compact">
            <div class="section-title">
              <el-icon><Clock /></el-icon>
              <span>生效时段</span>
            </div>
            <div class="section-body">
              <div class="time-row">
                <el-form-item label="开始时间" class="time-item">
                  <el-time-picker
                    v-model="createForm.effectStartTime"
                    placeholder="不限"
                    value-format="HH:mm:ss"
                    format="HH:mm:ss"
                    class="time-picker"
                    clearable
                  />
                </el-form-item>
                <el-form-item label="结束时间" class="time-item">
                  <el-time-picker
                    v-model="createForm.effectEndTime"
                    placeholder="不限"
                    value-format="HH:mm:ss"
                    format="HH:mm:ss"
                    class="time-picker"
                    clearable
                  />
                </el-form-item>
              </div>
              <div class="hint-text">
                <el-icon><InfoFilled /></el-icon>
                <span>留空表示全天生效；结束时间早于开始时间视为跨天时段。</span>
              </div>
            </div>
          </div>

          <!-- 消息配置 -->
          <div class="form-section compact">
            <div class="section-title">
              <el-icon><ChatDotRound /></el-icon>
              <span>消息配置</span>
            </div>
            <div class="section-body">
              <el-form-item label="消息间隔" prop="intervalSeconds">
                <el-input-number
                  v-model="createForm.intervalSeconds"
                  :min="0"
                  :max="300"
                  :step="1"
                  controls-position="right"
                  class="interval-input"
                />
                <span class="unit-text">秒（多条消息之间的发送间隔）</span>
              </el-form-item>

              <el-form-item label="消息列表" prop="items" class="items-form-item">
                <div class="message-items">
                  <div
                    v-for="(item, index) in createForm.items"
                    :key="index"
                    class="message-item"
                  >
                    <div class="item-header">
                      <div class="item-index">消息 {{ index + 1 }}</div>
                      <div class="item-actions">
                        <el-button
                          v-if="index > 0"
                          link
                          type="primary"
                          size="small"
                          @click.stop="moveItem(index, -1)"
                        >
                          <el-icon><ArrowUp /></el-icon>
                        </el-button>
                        <el-button
                          v-if="index < createForm.items.length - 1"
                          link
                          type="primary"
                          size="small"
                          @click.stop="moveItem(index, 1)"
                        >
                          <el-icon><ArrowDown /></el-icon>
                        </el-button>
                        <el-button
                          link
                          type="danger"
                          size="small"
                          @click.stop="removeItem(index)"
                        >
                          <el-icon><Delete /></el-icon>
                        </el-button>
                      </div>
                    </div>
                    <div class="item-body">
                      <el-form-item
                        :label="`类型`"
                        :prop="`items.${index}.msgType`"
                        :rules="[{ required: true, message: '请选择消息类型', trigger: 'change' }]"
                        class="item-type-item"
                      >
                        <el-select v-model="item.msgType" placeholder="消息类型" class="type-select">
                          <el-option
                            v-for="opt in materialTypeOptions"
                            :key="opt.value"
                            :label="opt.label"
                            :value="opt.value"
                          />
                        </el-select>
                      </el-form-item>
                      <el-form-item
                        :label="`内容`"
                        :prop="`items.${index}.content`"
                        :rules="[{ validator: validateItemContent(index), trigger: 'blur' }]"
                        class="item-content-item"
                      >
                        <div class="content-wrapper">
                          <el-input
                            v-model="item.content"
                            type="textarea"
                            :rows="3"
                            :placeholder="item.materialId ? '已选择素材，可直接修改或清空后重新选择' : '请输入自动回复的文本内容，或点击选择素材库素材'"
                            show-word-limit
                            maxlength="2000"
                          />
                          <div class="content-actions">
                            <el-button type="primary" plain size="small" @click="openMaterialSelector(index)">
                              <el-icon><PictureRounded /></el-icon>
                              <span>{{ item.materialId ? '更换素材' : '选择素材' }}</span>
                            </el-button>
                            <el-tag v-if="item.materialName" size="small" effect="dark" class="material-tag">
                              已选：{{ item.materialName }}
                            </el-tag>
                            <el-button v-if="item.materialId" type="danger" link size="small" @click="clearItemMaterial(index)">
                              <el-icon><CircleClose /></el-icon>
                              <span>清除素材</span>
                            </el-button>
                          </div>
                        </div>
                      </el-form-item>
                    </div>
                  </div>
                  <el-button
                    v-if="createForm.items.length < 10"
                    type="primary"
                    plain
                    class="add-item-btn"
                    @click="addItem"
                  >
                    <el-icon><Plus /></el-icon>
                    <span>添加消息</span>
                  </el-button>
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
      size="520px"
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
          <span class="detail-label">任务状态</span>
          <el-tag size="small" :type="currentTask.status === 1 ? 'success' : 'info'" effect="dark">
            {{ currentTask.status === 1 ? '开启' : '关闭' }}
          </el-tag>
        </div>
        <div class="detail-item">
          <span class="detail-label">生效时段</span>
          <span class="detail-value text-dim">{{ formatEffectTime(currentTask) }}</span>
        </div>
        <div class="detail-item">
          <span class="detail-label">消息间隔</span>
          <span class="detail-value text-dim">{{ currentTask.intervalSeconds || 0 }} 秒</span>
        </div>
        <div class="detail-item block">
          <span class="detail-label">消息列表</span>
          <div class="detail-items">
            <div
              v-for="(item, idx) in currentTask.items"
              :key="idx"
              class="detail-message-item"
            >
              <div class="detail-message-header">
                <span class="detail-message-index">消息 {{ idx + 1 }}</span>
                <el-tag size="small" :color="materialTypeColor(item.msgType)" effect="dark" class="type-tag">
                  {{ materialTypeMap[item.msgType] || '未知' }}
                </el-tag>
              </div>
              <div class="detail-preview-box">
                <div v-if="item.msgType === 2" class="preview-media">
                  <el-image :src="getMaterialPreviewUrl(item.content)" fit="contain" class="preview-img" />
                </div>
                <div v-else-if="item.msgType === 4" class="preview-media">
                  <video :src="getMaterialPreviewUrl(item.content)" :poster="getMaterialPreviewThumbUrl(item.content)" controls class="preview-video-player" />
                </div>
                <div v-else-if="item.msgType === 6" class="preview-file">
                  <el-icon class="preview-file-icon"><Document /></el-icon>
                  <div class="preview-file-info">
                    <div class="preview-file-name">{{ getMaterialPreviewFileName(item.content) || '文件' }}</div>
                    <el-link type="primary" :href="getMaterialPreviewUrl(item.content)" target="_blank">下载 / 预览</el-link>
                  </div>
                </div>
                <div v-else class="preview-text">
                  {{ parseTextContent(item.content) }}
                </div>
              </div>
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

    <!-- 执行记录抽屉 -->
    <el-drawer
      v-model="recordDrawerVisible"
      :title="`执行记录 - ${currentTask?.name || ''}`"
      size="900px"
      class="detail-drawer record-drawer"
      destroy-on-close
    >
      <div class="record-content">
        <div class="record-toolbar">
          <el-input
            v-model="recordQuery.newFriendWxid"
            placeholder="搜索新好友 wxid"
            clearable
            class="record-search"
            @keyup.enter="loadRecords"
          >
            <template #prefix>
              <el-icon><Search /></el-icon>
            </template>
          </el-input>
          <el-select
            v-model="recordQuery.agreeStatus"
            placeholder="同意状态"
            clearable
            class="record-filter"
            @change="loadRecords"
          >
            <el-option label="同意成功" :value="1" />
            <el-option label="同意失败" :value="0" />
          </el-select>
        </div>

        <el-table
          :data="recordList"
          v-loading="recordLoading"
          class="sci-table"
        >
          <el-table-column prop="newFriendWxid" label="新好友 wxid" min-width="160">
            <template #default="{ row }">
              <span class="text-mono">{{ row.newFriendWxid }}</span>
            </template>
          </el-table-column>
          <el-table-column prop="nickName" label="昵称" min-width="120">
            <template #default="{ row }">
              <span>{{ row.nickName || '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="同意好友" width="100" align="center">
            <template #default="{ row }">
              <el-tag size="small" :type="row.agreeStatus === 1 ? 'success' : 'danger'" effect="dark">
                {{ row.agreeStatus === 1 ? '成功' : '失败' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="发送结果" width="160" align="center">
            <template #default="{ row }">
              <div class="send-result">
                <span class="success-count">成功 {{ row.successCount || 0 }}</span>
                <span class="split">/</span>
                <span class="fail-count">失败 {{ row.failCount || 0 }}</span>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="明细" min-width="200">
            <template #default="{ row }">
              <div class="item-result-tags">
                <el-tag
                  v-for="(r, idx) in parseItemResults(row.itemResults)"
                  :key="idx"
                  size="small"
                  :type="r.success ? 'success' : 'danger'"
                  effect="plain"
                  class="result-tag"
                  :title="r.errorMsg || ''"
                >
                  消息{{ idx + 1 }}
                </el-tag>
              </div>
            </template>
          </el-table-column>
          <el-table-column prop="createTime" label="执行时间" min-width="160">
            <template #default="{ row }">
              <span class="text-dim">{{ row.createTime || '-' }}</span>
            </template>
          </el-table-column>
          <template #empty>
            <div class="empty-state small">
              <p>暂无执行记录</p>
            </div>
          </template>
        </el-table>

        <div class="pagination-wrapper">
          <el-pagination
            v-model:current-page="recordQuery.pageNum"
            v-model:page-size="recordQuery.pageSize"
            :page-sizes="[10, 20, 50]"
            :total="recordTotal"
            layout="total, sizes, prev, pager, next"
            background
            @size-change="loadRecords"
            @current-change="loadRecords"
          />
        </div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createNewCustomerReplyTask,
  updateNewCustomerReplyTask,
  pageNewCustomerReplyTasks,
  getNewCustomerReplyTaskDetail,
  toggleNewCustomerReplyTask,
  deleteNewCustomerReplyTask,
  pageNewCustomerReplyRecords
} from '@/api/newCustomerReplyTask'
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
  status: 1,
  intervalSeconds: 0,
  effectStartTime: '',
  effectEndTime: '',
  items: []
})

const createRules = {
  name: [{ required: true, message: '请输入任务名称', trigger: 'blur' }],
  appId: [{ required: true, message: '请选择微信账号', trigger: 'change' }],
  status: [{ required: true, message: '请选择任务状态', trigger: 'change' }],
  items: [
    {
      validator: (rule, value, callback) => {
        if (!value || value.length === 0) {
          callback(new Error('请至少配置一条消息'))
          return
        }
        for (let i = 0; i < value.length; i++) {
          const item = value[i]
          if (!item.msgType) {
            callback(new Error(`消息 ${i + 1} 类型不能为空`))
            return
          }
          if (!item.content && !item.materialId) {
            callback(new Error(`消息 ${i + 1} 请输入内容或选择素材`))
            return
          }
        }
        callback()
      },
      trigger: 'change'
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
const selectedMaterialRow = ref(null)
const currentMaterialItemIndex = ref(null)

const materialTypeOptions = [
  { value: 1, label: '图片' },
  { value: 2, label: '文本' },
  { value: 3, label: '小程序' },
  { value: 4, label: '视频' },
  { value: 5, label: '链接' },
  { value: 6, label: '文件' }
]

const materialTypeMap = {
  1: '图片',
  2: '文本',
  3: '小程序',
  4: '视频',
  5: '链接',
  6: '文件'
}

const materialTypeColors = {
  1: '#5b8cff',
  2: '#67c23a',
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

const currentTaskAccountName = computed(() => {
  const account = currentTaskAccount.value
  if (!account) return currentTask.value?.appId || '-'
  return account.nickName || account.wxid || account.appId || '-'
})

const formatEffectTime = (row) => {
  if (!row) return '全天'
  const start = row.effectStartTime
  const end = row.effectEndTime
  if (!start && !end) return '全天'
  if (start && end) return `${start} ~ ${end}`
  if (start) return `${start} 起`
  if (end) return `至 ${end}`
  return '全天'
}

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

const parseItemResults = (itemResults) => {
  if (!itemResults) return []
  try {
    return JSON.parse(itemResults)
  } catch (e) {
    return []
  }
}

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
const openMaterialSelector = (index) => {
  currentMaterialItemIndex.value = index
  materialDialogVisible.value = true
  materialKeyword.value = ''
  materialType.value = createForm.items[index]?.msgType || null
  materialPageNum.value = 1
  selectedMaterialId.value = createForm.items[index]?.materialId || null
  selectedMaterialRow.value = null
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
    selectedMaterialRow.value = row
  }
}

// 确认选择素材
const confirmMaterial = () => {
  const row = selectedMaterialRow.value || materialList.value.find((item) => item.id === selectedMaterialId.value)
  if (!row) {
    ElMessage.warning('请先选择一个素材')
    return
  }
  const index = currentMaterialItemIndex.value
  if (index === null || index < 0 || index >= createForm.items.length) {
    materialDialogVisible.value = false
    return
  }
  const item = createForm.items[index]
  item.materialId = row.id
  item.materialName = row.name
  item.msgType = row.type
  item.content = formatMaterialPreview(row)
  materialDialogVisible.value = false
  createFormRef.value?.validateField(`items.${index}.content`)
}

// 清除已选素材
const clearItemMaterial = (index) => {
  const item = createForm.items[index]
  item.materialId = null
  item.materialName = ''
  item.content = ''
  createFormRef.value?.validateField(`items.${index}.content`)
}

// 加载任务列表
const loadTaskList = async () => {
  loading.value = true
  try {
    const res = await pageNewCustomerReplyTasks({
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
    const res = await getNewCustomerReplyTaskDetail(row.id)
    const data = res.data || {}
    createForm.name = data.name || ''
    createForm.appId = data.appId || ''
    createForm.status = data.status ?? 1
    createForm.intervalSeconds = data.intervalSeconds || 0
    createForm.effectStartTime = data.effectStartTime || ''
    createForm.effectEndTime = data.effectEndTime || ''
    createForm.items = (data.items || []).map((item) => ({
      id: item.id || null,
      sortOrder: item.sortOrder ?? 0,
      msgType: item.msgType ?? 2,
      content: item.content || '',
      materialId: item.materialId || null,
      materialName: ''
    }))
    // 异步补全素材名称
    for (const item of createForm.items) {
      if (item.materialId) {
        try {
          const materialRes = await getMaterialById(item.materialId)
          const materialData = materialRes.data || {}
          item.materialName = materialData.name || formatMaterialPreview(materialData) || '已选素材'
        } catch (e) {
          item.materialName = formatMaterialPreview({ content: item.content }) || '已选素材'
        }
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
  createForm.status = 1
  createForm.intervalSeconds = 0
  createForm.effectStartTime = ''
  createForm.effectEndTime = ''
  createForm.items = [
    {
      sortOrder: 0,
      msgType: 2,
      content: '',
      materialId: null,
      materialName: ''
    }
  ]
  nextTick(() => {
    createFormRef.value?.clearValidate()
  })
}

const addItem = () => {
  createForm.items.push({
    sortOrder: createForm.items.length,
    msgType: 2,
    content: '',
    materialId: null,
    materialName: ''
  })
}

const removeItem = (index) => {
  if (createForm.items.length <= 1) {
    ElMessage.warning('至少需要保留一条消息')
    return
  }
  createForm.items.splice(index, 1)
  createForm.items.forEach((item, idx) => {
    item.sortOrder = idx
  })
}

const moveItem = (index, direction) => {
  const newIndex = index + direction
  if (newIndex < 0 || newIndex >= createForm.items.length) return
  const temp = createForm.items[index]
  createForm.items[index] = createForm.items[newIndex]
  createForm.items[newIndex] = temp
  createForm.items.forEach((item, idx) => {
    item.sortOrder = idx
  })
}

const validateItemContent = (index) => {
  return (rule, value, callback) => {
    const item = createForm.items[index]
    if (!item.content && !item.materialId) {
      callback(new Error('请输入内容或选择素材'))
    } else {
      callback()
    }
  }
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
        status: createForm.status,
        intervalSeconds: createForm.intervalSeconds || 0,
        effectStartTime: createForm.effectStartTime || null,
        effectEndTime: createForm.effectEndTime || null,
        items: createForm.items.map((item, idx) => ({
          id: item.id,
          sortOrder: idx,
          msgType: item.msgType,
          content: item.content,
          materialId: item.materialId
        }))
      }
      if (isEdit.value) {
        await updateNewCustomerReplyTask(editTaskId.value, params)
        ElMessage.success('任务编辑成功')
      } else {
        await createNewCustomerReplyTask(params)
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
    await toggleNewCustomerReplyTask(row.id, status)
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
      await deleteNewCustomerReplyTask(row.id)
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
    const res = await getNewCustomerReplyTaskDetail(row.id)
    currentTask.value = res.data || null
    detailDrawerVisible.value = true
  } catch (error) {
    console.error(error)
  }
}

// 执行记录
const recordDrawerVisible = ref(false)
const recordLoading = ref(false)
const recordList = ref([])
const recordTotal = ref(0)
const recordQuery = reactive({
  taskId: null,
  newFriendWxid: '',
  agreeStatus: null,
  pageNum: 1,
  pageSize: 10
})

const showRecords = (row) => {
  currentTask.value = row
  recordQuery.taskId = row.id
  recordQuery.newFriendWxid = ''
  recordQuery.agreeStatus = null
  recordQuery.pageNum = 1
  recordDrawerVisible.value = true
  loadRecords()
}

const loadRecords = async () => {
  recordLoading.value = true
  try {
    const res = await pageNewCustomerReplyRecords({
      taskId: recordQuery.taskId,
      newFriendWxid: recordQuery.newFriendWxid,
      agreeStatus: recordQuery.agreeStatus,
      pageNum: recordQuery.pageNum,
      pageSize: recordQuery.pageSize
    })
    const data = res.data || {}
    recordList.value = data.list || []
    recordTotal.value = data.total || 0
  } catch (error) {
    console.error(error)
  } finally {
    recordLoading.value = false
  }
}

onMounted(() => {
  loadAccountList()
  loadTaskList()
})
</script>

<style lang="scss" scoped>
.new-customer-container {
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
  background: linear-gradient(135deg, #10b981, #06b6d4);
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
  background: linear-gradient(135deg, #10b981, #06b6d4);
  border: none;
  box-shadow: 0 4px 12px rgba(6, 182, 212, 0.2);
}

.create-btn:hover {
  background: linear-gradient(135deg, #059669, #0891b2);
  box-shadow: 0 6px 15px rgba(6, 182, 212, 0.25);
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

.time-row {
  display: flex;
  gap: 16px;
}

.time-item {
  flex: 1;
  margin-bottom: 0;
}

.time-picker {
  width: 100%;
}

.hint-text {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-top: 12px;
  color: #64748b;
  font-size: 12px;
}

.interval-input {
  width: 120px;
}

.unit-text {
  margin-left: 10px;
  color: #94a3b8;
  font-size: 13px;
}

.items-form-item {
  margin-bottom: 0;
}

.message-items {
  display: flex;
  flex-direction: column;
  gap: 12px;
  width: 100%;
}

.message-item {
  border-radius: 12px;
  background: rgba(15, 23, 42, 0.6);
  border: 1px solid rgba(148, 163, 184, 0.1);
  overflow: hidden;
  transition: all 0.25s ease;
}

.item-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 14px;
  background: rgba(91, 140, 255, 0.08);
  border-bottom: 1px solid rgba(148, 163, 184, 0.08);
}

.item-index {
  color: #f1f5f9;
  font-size: 13px;
  font-weight: 600;
}

.item-actions {
  display: flex;
  align-items: center;
  gap: 4px;
}

.item-body {
  padding: 14px;
}

.item-type-item {
  margin-bottom: 12px;
}

.type-select {
  width: 160px;
}

.item-content-item {
  margin-bottom: 0;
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

.add-item-btn {
  align-self: flex-start;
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

.detail-items {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.detail-message-item {
  border-radius: 12px;
  background: rgba(30, 41, 59, 0.9);
  border: 1px solid rgba(148, 163, 184, 0.15);
  overflow: hidden;
}

.detail-message-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 14px;
  background: rgba(91, 140, 255, 0.08);
  border-bottom: 1px solid rgba(148, 163, 184, 0.1);
}

.detail-message-index {
  color: #f1f5f9;
  font-size: 13px;
  font-weight: 600;
}

.detail-preview-box {
  width: 100%;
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

.record-content {
  padding: 20px 24px;
  min-height: 100%;
  background: rgba(15, 23, 42, 0.98);
}

.record-toolbar {
  display: flex;
  gap: 12px;
  margin-bottom: 16px;
}

.record-search {
  width: 260px;
}

.record-filter {
  width: 140px;
}

.send-result {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  font-size: 13px;
}

.success-count {
  color: #67c23a;
}

.fail-count {
  color: #f56c6c;
}

.split {
  color: #64748b;
}

.item-result-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.result-tag {
  cursor: default;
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
