import request from '@/utils/request'

/**
 * 创建关键字回复任务
 * @param {Object} data 任务参数
 */
export const createKeywordReplyTask = (data) => {
  return request({
    url: '/keyword-reply-task',
    method: 'post',
    data
  })
}

/**
 * 编辑关键字回复任务
 * @param {number} id 任务 ID
 * @param {Object} data 任务参数
 */
export const updateKeywordReplyTask = (id, data) => {
  return request({
    url: `/keyword-reply-task/${id}`,
    method: 'put',
    data
  })
}

/**
 * 分页查询关键字回复任务列表
 * @param {Object} params 分页参数
 */
export const pageKeywordReplyTasks = (params) => {
  return request({
    url: '/keyword-reply-task/page',
    method: 'get',
    params
  })
}

/**
 * 查询任务详情
 * @param {number} id 任务 ID
 */
export const getKeywordReplyTaskDetail = (id) => {
  return request({
    url: `/keyword-reply-task/${id}`,
    method: 'get'
  })
}

/**
 * 切换任务开启/关闭状态
 * @param {number} id 任务 ID
 * @param {number} status 状态：0-关闭，1-开启
 */
export const toggleKeywordReplyTask = (id, status) => {
  return request({
    url: `/keyword-reply-task/${id}/toggle`,
    method: 'post',
    params: { status }
  })
}

/**
 * 删除任务
 * @param {number} id 任务 ID
 */
export const deleteKeywordReplyTask = (id) => {
  return request({
    url: `/keyword-reply-task/${id}`,
    method: 'delete'
  })
}
