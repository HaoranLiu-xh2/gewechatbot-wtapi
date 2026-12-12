package com.example.admin.service;

import com.example.admin.common.page.PageQuery;
import com.example.admin.common.page.PageResult;
import com.example.admin.dto.WxKeywordReplyTaskCreateDTO;
import com.example.admin.entity.WxKeywordReplyTask;

/**
 * 关键字回复任务业务接口
 *
 * @author example
 */
public interface WxKeywordReplyTaskService {

    /**
     * 创建关键字回复任务
     *
     * @param dto 任务参数
     * @return 任务 ID
     */
    Long createTask(WxKeywordReplyTaskCreateDTO dto);

    /**
     * 编辑关键字回复任务
     *
     * @param taskId 任务 ID
     * @param dto    任务参数
     */
    void updateTask(Long taskId, WxKeywordReplyTaskCreateDTO dto);

    /**
     * 分页查询关键字回复任务列表
     *
     * @param query 分页参数
     * @return 分页结果
     */
    PageResult<WxKeywordReplyTask> pageTasks(PageQuery query);

    /**
     * 查询任务详情
     *
     * @param taskId 任务 ID
     * @return 任务详情
     */
    WxKeywordReplyTask getTaskDetail(Long taskId);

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
     * 处理收到的消息，匹配关键字并自动回复
     *
     * @param appId     微信应用 ID
     * @param ownerWxid 当前登录微信的 wxid
     * @param fromWxid  消息发送方 wxid
     * @param content   消息内容
     */
    void handleIncomingMessage(String appId, String ownerWxid, String fromWxid, String content);
}
