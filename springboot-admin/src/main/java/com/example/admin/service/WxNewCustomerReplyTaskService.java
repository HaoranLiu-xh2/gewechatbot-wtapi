package com.example.admin.service;

import com.example.admin.common.page.PageQuery;
import com.example.admin.common.page.PageResult;
import com.example.admin.dto.WxNewCustomerReplyRecordQueryDTO;
import com.example.admin.dto.WxNewCustomerReplyTaskCreateDTO;
import com.example.admin.entity.WxNewCustomerReplyRecord;
import com.example.admin.entity.WxNewCustomerReplyTask;
import com.example.admin.vo.WxNewCustomerReplyTaskDetailVO;

/**
 * 新客户应答任务业务接口
 *
 * @author example
 */
public interface WxNewCustomerReplyTaskService {

    /**
     * 创建新客户应答任务
     *
     * @param dto 任务参数
     * @return 任务 ID
     */
    Long createTask(WxNewCustomerReplyTaskCreateDTO dto);

    /**
     * 编辑新客户应答任务
     *
     * @param taskId 任务 ID
     * @param dto    任务参数
     */
    void updateTask(Long taskId, WxNewCustomerReplyTaskCreateDTO dto);

    /**
     * 分页查询新客户应答任务列表
     *
     * @param query 分页参数
     * @return 分页结果
     */
    PageResult<WxNewCustomerReplyTask> pageTasks(PageQuery query);

    /**
     * 查询任务详情（包含消息项）
     *
     * @param taskId 任务 ID
     * @return 任务详情
     */
    WxNewCustomerReplyTaskDetailVO getTaskDetail(Long taskId);

    /**
     * 删除任务
     *
     * @param taskId 任务 ID
     */
    void deleteTask(Long taskId);

    /**
     * 切换任务开启/关闭状态
     *
     * @param taskId 任务 ID
     * @param status 状态：0-关闭，1-开启
     */
    void toggleStatus(Long taskId, Integer status);

    /**
     * 处理新客户好友申请事件：同意添加好友并发送欢迎消息
     *
     * @param appId           微信应用 ID
     * @param ownerWxid       当前登录微信的 wxid
     * @param newFriendWxid   新好友 wxid
     * @param encryptUserName 好友申请 encryptusername（v3）
     * @param ticket          好友申请 ticket（v4）
     * @param scene           好友申请来源 scene
     * @param contactData     回调解析后的联系人数据
     */
    void handleNewCustomerReceived(String appId, String ownerWxid, String newFriendWxid,
                                   String encryptUserName, String ticket, Integer scene,
                                   java.util.Map<String, Object> contactData);

    /**
     * 分页查询执行记录
     *
     * @param query 查询参数
     * @return 分页结果
     */
    PageResult<WxNewCustomerReplyRecord> pageRecords(WxNewCustomerReplyRecordQueryDTO query);
}
