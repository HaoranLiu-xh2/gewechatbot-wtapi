import request from '@/utils/request'

/**
 * 创建新客户应答任务
 * @param {Object} data 任务参数
 */
export const createNewCustomerReplyTask = (data) => {
  return request({
    url: '/new-customer-reply-task',
    method: 'post',
    data
  })
}

/**
 * 编辑新客户应答任务
 * @param {number} id 任务 ID
 * @param {Object} data 任务参数
 */
export const updateNewCustomerReplyTask = (id, data) => {
  return request({
    url: `/new-customer-reply-task/${id}`,
    method: 'put',
    data
  })
}

/**
 * 分页查询新客户应答任务列表
 * @param {Object} params 分页参数
 */
export const pageNewCustomerReplyTasks = (params) => {
  return request({
    url: '/new-customer-reply-task/page',
    method: 'get',
    params
  })
}

/**
 * 查询任务详情
 * @param {number} id 任务 ID
 */
export const getNewCustomerReplyTaskDetail = (id) => {
  return request({
    url: `/new-customer-reply-task/${id}`,
    method: 'get'
  })
}

/**
 * 切换任务开启/关闭状态
 * @param {number} id 任务 ID
 * @param {number} status 状态：0-关闭，1-开启
 */
export const toggleNewCustomerReplyTask = (id, status) => {
  return request({
    url: `/new-customer-reply-task/${id}/toggle`,
    method: 'post',
    params: { status }
  })
}

/**
 * 删除任务
 * @param {number} id 任务 ID
 */
export const deleteNewCustomerReplyTask = (id) => {
  return request({
    url: `/new-customer-reply-task/${id}`,
    method: 'delete'
  })
}

/**
 * 分页查询执行记录
 * @param {Object} params 查询参数
 */
export const pageNewCustomerReplyRecords = (params) => {
  return request({
    url: '/new-customer-reply-task/record/page',
    method: 'get',
    params
  })
}
