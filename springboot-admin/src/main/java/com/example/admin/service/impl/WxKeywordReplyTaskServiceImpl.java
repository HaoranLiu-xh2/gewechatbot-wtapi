package com.example.admin.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.admin.common.constant.CommonConstant;
import com.example.admin.common.exception.BusinessException;
import com.example.admin.common.page.PageQuery;
import com.example.admin.common.page.PageResult;
import com.example.admin.common.utils.MaterialSendHelper;
import com.example.admin.common.utils.UserContext;
import com.example.admin.dto.WxKeywordReplyTaskCreateDTO;
import com.example.admin.entity.Material;
import com.example.admin.entity.WxAccount;
import com.example.admin.entity.WxKeywordReplyTask;
import com.example.admin.mapper.MaterialMapper;
import com.example.admin.mapper.WxAccountMapper;
import com.example.admin.mapper.WxKeywordReplyTaskMapper;
import com.example.admin.event.WxMessageReceivedEvent;
import com.example.admin.service.WxKeywordReplyTaskService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * 关键字回复任务业务实现类
 *
 * @author example
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WxKeywordReplyTaskServiceImpl extends ServiceImpl<WxKeywordReplyTaskMapper, WxKeywordReplyTask>
        implements WxKeywordReplyTaskService {

    private static final Integer STATUS_DISABLED = 0;
    private static final Integer STATUS_ENABLED = 1;

    private static final Integer MATCH_TYPE_CONTAINS = 1;
    private static final Integer MATCH_TYPE_EXACT = 2;

    private static final int MATERIAL_TYPE_IMAGE = 1;
    private static final int MATERIAL_TYPE_TEXT = 2;
    private static final int MATERIAL_TYPE_MINI_APP = 3;
    private static final int MATERIAL_TYPE_VIDEO = 4;
    private static final int MATERIAL_TYPE_LINK = 5;
    private static final int MATERIAL_TYPE_FILE = 6;

    private final WxKeywordReplyTaskMapper wxKeywordReplyTaskMapper;
    private final WxAccountMapper wxAccountMapper;
    private final MaterialMapper materialMapper;
    private final MaterialSendHelper materialSendHelper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createTask(WxKeywordReplyTaskCreateDTO dto) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(com.example.admin.common.result.ResultCode.UNAUTHORIZED);
        }

        WxAccount account = validateAccount(userId, dto.getAppId());
        if (StrUtil.isBlank(account.getWxid())) {
            throw new BusinessException("所选微信账号缺少 wxid，无法创建任务");
        }

        MaterialContent materialContent = resolveMaterial(userId, dto.getMaterialId(), dto.getContent());

        WxKeywordReplyTask task = new WxKeywordReplyTask();
        task.setUserId(userId);
        task.setAppId(dto.getAppId());
        task.setOwnerWxid(account.getWxid());
        task.setName(dto.getName());
        task.setKeyword(dto.getKeyword());
        task.setMatchType(dto.getMatchType());
        task.setMsgType(materialContent.getMsgType());
        task.setContent(materialContent.getContent());
        task.setMaterialId(dto.getMaterialId());
        task.setStatus(dto.getStatus());
        wxKeywordReplyTaskMapper.insert(task);

        return task.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateTask(Long taskId, WxKeywordReplyTaskCreateDTO dto) {
        Long userId = UserContext.getUserId();
        WxKeywordReplyTask exist = getAndValidateTask(taskId, userId);

        WxAccount account = validateAccount(userId, dto.getAppId());
        if (StrUtil.isBlank(account.getWxid())) {
            throw new BusinessException("所选微信账号缺少 wxid，无法创建任务");
        }

        MaterialContent materialContent = resolveMaterial(userId, dto.getMaterialId(), dto.getContent());

        exist.setAppId(dto.getAppId());
        exist.setOwnerWxid(account.getWxid());
        exist.setName(dto.getName());
        exist.setKeyword(dto.getKeyword());
        exist.setMatchType(dto.getMatchType());
        exist.setMsgType(materialContent.getMsgType());
        exist.setContent(materialContent.getContent());
        exist.setMaterialId(dto.getMaterialId());
        exist.setStatus(dto.getStatus());
        wxKeywordReplyTaskMapper.updateById(exist);
    }

    @Override
    public PageResult<WxKeywordReplyTask> pageTasks(PageQuery query) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(com.example.admin.common.result.ResultCode.UNAUTHORIZED);
        }

        LambdaQueryWrapper<WxKeywordReplyTask> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(WxKeywordReplyTask::getUserId, userId);
        if (StrUtil.isNotBlank(query.getKeyword())) {
            wrapper.and(w -> w.like(WxKeywordReplyTask::getName, query.getKeyword())
                    .or()
                    .like(WxKeywordReplyTask::getKeyword, query.getKeyword()));
        }
        wrapper.orderByDesc(WxKeywordReplyTask::getCreateTime);

        IPage<WxKeywordReplyTask> page = new Page<>(query.getPageNum(), query.getPageSize());
        wxKeywordReplyTaskMapper.selectPage(page, wrapper);
        return PageResult.build(page);
    }

    @Override
    public WxKeywordReplyTask getTaskDetail(Long taskId) {
        Long userId = UserContext.getUserId();
        return getAndValidateTask(taskId, userId);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteTask(Long taskId) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(com.example.admin.common.result.ResultCode.UNAUTHORIZED);
        }

        int rows = wxKeywordReplyTaskMapper.physicalDeleteById(taskId, userId);
        if (rows == 0) {
            throw new BusinessException("任务不存在或无权删除");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void toggleStatus(Long taskId, Integer status) {
        Long userId = UserContext.getUserId();
        WxKeywordReplyTask task = getAndValidateTask(taskId, userId);
        if (!STATUS_ENABLED.equals(status) && !STATUS_DISABLED.equals(status)) {
            throw new BusinessException("状态值非法");
        }
        task.setStatus(status);
        wxKeywordReplyTaskMapper.updateById(task);
    }

    @EventListener
    @Async("wxKeywordReplyTaskExecutor")
    public void onWxMessageReceived(WxMessageReceivedEvent event) {
        try {
            handleIncomingMessage(event.getAppId(), event.getOwnerWxid(), event.getFromWxid(), event.getContent());
        } catch (Exception e) {
            log.error("处理消息接收事件异常：appId={}，fromWxid={}", event.getAppId(), event.getFromWxid(), e);
        }
    }

    @Override
    public void handleIncomingMessage(String appId, String ownerWxid, String fromWxid, String content) {
        if (StrUtil.isBlank(content) || StrUtil.isBlank(fromWxid) || StrUtil.isBlank(ownerWxid)) {
            return;
        }

        // 不回复群聊消息，避免误触发
        if (fromWxid.endsWith("@chatroom")) {
            return;
        }

        // 查询该账号下所有开启的任务
        LambdaQueryWrapper<WxKeywordReplyTask> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(WxKeywordReplyTask::getAppId, appId)
                .eq(WxKeywordReplyTask::getOwnerWxid, ownerWxid)
                .eq(WxKeywordReplyTask::getStatus, STATUS_ENABLED)
                .eq(WxKeywordReplyTask::getDeleted, CommonConstant.DELETED_NO);
        List<WxKeywordReplyTask> tasks = wxKeywordReplyTaskMapper.selectList(wrapper);
        if (tasks.isEmpty()) {
            return;
        }

        // 收集所有命中的任务
        List<WxKeywordReplyTask> matchedTasks = new ArrayList<>();
        String lowerContent = content.toLowerCase();
        for (WxKeywordReplyTask task : tasks) {
            String keyword = task.getKeyword();
            if (StrUtil.isBlank(keyword)) {
                continue;
            }
            boolean matched;
            if (MATCH_TYPE_EXACT.equals(task.getMatchType())) {
                matched = keyword.equalsIgnoreCase(content.trim());
            } else {
                matched = lowerContent.contains(keyword.toLowerCase());
            }
            if (matched) {
                matchedTasks.add(task);
            }
        }

        if (matchedTasks.isEmpty()) {
            return;
        }

        // 按创建时间正序排列，先创建的先发送
        matchedTasks.sort(Comparator.comparing(WxKeywordReplyTask::getCreateTime, Comparator.nullsLast(Comparator.naturalOrder())));

        log.info("关键字共匹配 {} 个任务：appId={}，fromWxid={}，taskIds={}",
                matchedTasks.size(), appId, fromWxid,
                matchedTasks.stream().map(WxKeywordReplyTask::getId).collect(Collectors.toList()));

        // 收到消息后先随机等待 5-8 秒再回复
        int initialDelay = ThreadLocalRandom.current().nextInt(5000, 8001);
        log.info("关键字回复将在 {}ms 后开始执行：appId={}，fromWxid={}", initialDelay, appId, fromWxid);
        try {
            Thread.sleep(initialDelay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("关键字回复初始延迟被中断");
            return;
        }

        // 异步间隔循环发送
        Long userId = matchedTasks.get(0).getUserId();
        try {
            UserContext.setUser(userId, "");
            for (int i = 0; i < matchedTasks.size(); i++) {
                WxKeywordReplyTask task = matchedTasks.get(i);
                try {
                    boolean success = materialSendHelper.send(appId, fromWxid, task.getMsgType(), task.getContent());
                    if (success) {
                        log.info("关键字回复发送成功：appId={}，toWxid={}，taskId={}，keyword={}",
                                appId, fromWxid, task.getId(), task.getKeyword());
                    } else {
                        log.warn("关键字回复发送失败：appId={}，toWxid={}，taskId={}，keyword={}",
                                appId, fromWxid, task.getId(), task.getKeyword());
                    }
                } catch (Exception e) {
                    log.error("关键字回复发送异常：appId={}，toWxid={}，taskId={}，keyword={}",
                            appId, fromWxid, task.getId(), task.getKeyword(), e);
                }
                // 任务之间间隔 2-5 秒随机，最后一条不等待
                if (i < matchedTasks.size() - 1) {
                    int interval = ThreadLocalRandom.current().nextInt(2000, 5001);
                    try {
                        Thread.sleep(interval);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        log.warn("关键字回复间隔等待被中断");
                        break;
                    }
                }
            }
        } finally {
            UserContext.clear();
        }
    }

    private WxAccount validateAccount(Long userId, String appId) {
        LambdaQueryWrapper<WxAccount> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(WxAccount::getUserId, userId);
        wrapper.eq(WxAccount::getAppId, appId)
                .eq(WxAccount::getDeleted, 0)
                .last("LIMIT 1");
        WxAccount account = wxAccountMapper.selectOne(wrapper);
        if (account == null) {
            throw new BusinessException("微信账号不存在或无权操作");
        }
        return account;
    }

    private WxKeywordReplyTask getAndValidateTask(Long taskId, Long userId) {
        if (userId == null) {
            throw new BusinessException(com.example.admin.common.result.ResultCode.UNAUTHORIZED);
        }
        LambdaQueryWrapper<WxKeywordReplyTask> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(WxKeywordReplyTask::getId, taskId);
        wrapper.eq(WxKeywordReplyTask::getUserId, userId);
        WxKeywordReplyTask task = wxKeywordReplyTaskMapper.selectOne(wrapper);
        if (task == null) {
            throw new BusinessException("任务不存在或无权访问");
        }
        return task;
    }

    private MaterialContent resolveMaterial(Long userId, Long materialId, String content) {
        if (materialId == null) {
            if (StrUtil.isBlank(content)) {
                throw new BusinessException("请输入回复内容或选择素材");
            }
            return new MaterialContent(MATERIAL_TYPE_TEXT, content);
        }

        Material material = materialMapper.selectById(materialId);
        if (material == null || CommonConstant.DELETED_YES.equals(material.getDeleted())) {
            throw new BusinessException("所选素材不存在");
        }
        if (!Objects.equals(material.getUserId(), userId)) {
            throw new BusinessException("无权使用他人素材");
        }
        return new MaterialContent(material.getType(), material.getContent());
    }

    private static class MaterialContent {
        private final Integer msgType;
        private final String content;

        MaterialContent(Integer msgType, String content) {
            this.msgType = msgType;
            this.content = content;
        }

        Integer getMsgType() {
            return msgType;
        }

        String getContent() {
            return content;
        }
    }
}
