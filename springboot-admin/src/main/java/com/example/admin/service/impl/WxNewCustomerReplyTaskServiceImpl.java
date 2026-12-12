package com.example.admin.service.impl;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.alibaba.fastjson2.TypeReference;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.admin.common.constant.CommonConstant;
import com.example.admin.common.exception.BusinessException;
import com.example.admin.common.page.PageQuery;
import com.example.admin.common.page.PageResult;
import com.example.admin.common.utils.HttpClientUtil;
import com.example.admin.common.utils.MaterialSendHelper;
import com.example.admin.common.utils.UserContext;
import com.example.admin.dto.WxNewCustomerReplyRecordQueryDTO;
import com.example.admin.dto.WxNewCustomerReplyTaskCreateDTO;
import com.example.admin.dto.WxNewCustomerReplyTaskItemDTO;
import com.example.admin.entity.Material;
import com.example.admin.entity.User;
import com.example.admin.entity.WxAccount;
import com.example.admin.entity.WxNewCustomerReplyRecord;
import com.example.admin.entity.WxNewCustomerReplyTask;
import com.example.admin.entity.WxNewCustomerReplyTaskItem;
import com.example.admin.event.WxNewCustomerReceivedEvent;
import com.example.admin.mapper.MaterialMapper;
import com.example.admin.mapper.UserMapper;
import com.example.admin.mapper.WxAccountMapper;
import com.example.admin.mapper.WxNewCustomerReplyRecordMapper;
import com.example.admin.mapper.WxNewCustomerReplyTaskItemMapper;
import com.example.admin.mapper.WxNewCustomerReplyTaskMapper;
import com.example.admin.service.WxNewCustomerReplyTaskService;
import com.example.admin.vo.WxNewCustomerReplyTaskDetailVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

/**
 * 新客户应答任务业务实现类
 *
 * @author example
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WxNewCustomerReplyTaskServiceImpl
        extends ServiceImpl<WxNewCustomerReplyTaskMapper, WxNewCustomerReplyTask>
        implements WxNewCustomerReplyTaskService {

    private static final String WX_API_BASE = "https://wx.chuapi.com";

    private static final String API_ADD_CONTACTS = "/finder/v2/api/contacts/addContacts";

    private static final Integer STATUS_DISABLED = 0;
    private static final Integer STATUS_ENABLED = 1;

    private static final int AGREE_STATUS_FAIL = 0;
    private static final int AGREE_STATUS_SUCCESS = 1;

    private static final int MATERIAL_TYPE_IMAGE = 1;
    private static final int MATERIAL_TYPE_TEXT = 2;
    private static final int MATERIAL_TYPE_MINI_APP = 3;
    private static final int MATERIAL_TYPE_VIDEO = 4;
    private static final int MATERIAL_TYPE_LINK = 5;
    private static final int MATERIAL_TYPE_FILE = 6;

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final WxNewCustomerReplyTaskMapper wxNewCustomerReplyTaskMapper;
    private final WxNewCustomerReplyTaskItemMapper wxNewCustomerReplyTaskItemMapper;
    private final WxNewCustomerReplyRecordMapper wxNewCustomerReplyRecordMapper;
    private final WxAccountMapper wxAccountMapper;
    private final MaterialMapper materialMapper;
    private final UserMapper userMapper;
    private final MaterialSendHelper materialSendHelper;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createTask(WxNewCustomerReplyTaskCreateDTO dto) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(com.example.admin.common.result.ResultCode.UNAUTHORIZED);
        }

        WxAccount account = validateAccount(userId, dto.getAppId());
        if (StrUtil.isBlank(account.getWxid())) {
            throw new BusinessException("所选微信账号缺少 wxid，无法创建任务");
        }

        if (CollectionUtils.isEmpty(dto.getItems())) {
            throw new BusinessException("请至少配置一条回复消息");
        }
        List<ResolvedItem> resolvedItems = resolveItems(userId, dto.getItems());

        WxNewCustomerReplyTask task = new WxNewCustomerReplyTask();
        task.setUserId(userId);
        task.setAppId(dto.getAppId());
        task.setOwnerWxid(account.getWxid());
        task.setName(dto.getName());
        task.setIntervalSeconds(defaultIntervalSeconds(dto.getIntervalSeconds()));
        task.setEffectStartTime(dto.getEffectStartTime());
        task.setEffectEndTime(dto.getEffectEndTime());
        // 兼容旧字段，取第一条消息
        ResolvedItem first = resolvedItems.get(0);
        task.setMsgType(first.getMsgType());
        task.setContent(first.getContent());
        task.setMaterialId(dto.getItems().get(0).getMaterialId());
        task.setStatus(dto.getStatus());
        wxNewCustomerReplyTaskMapper.insert(task);

        saveItems(task.getId(), resolvedItems, dto.getItems());
        return task.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateTask(Long taskId, WxNewCustomerReplyTaskCreateDTO dto) {
        Long userId = UserContext.getUserId();
        WxNewCustomerReplyTask exist = getAndValidateTask(taskId, userId);

        WxAccount account = validateAccount(userId, dto.getAppId());
        if (StrUtil.isBlank(account.getWxid())) {
            throw new BusinessException("所选微信账号缺少 wxid，无法创建任务");
        }

        if (CollectionUtils.isEmpty(dto.getItems())) {
            throw new BusinessException("请至少配置一条回复消息");
        }
        List<ResolvedItem> resolvedItems = resolveItems(userId, dto.getItems());

        exist.setAppId(dto.getAppId());
        exist.setOwnerWxid(account.getWxid());
        exist.setName(dto.getName());
        exist.setIntervalSeconds(defaultIntervalSeconds(dto.getIntervalSeconds()));
        exist.setEffectStartTime(dto.getEffectStartTime());
        exist.setEffectEndTime(dto.getEffectEndTime());
        ResolvedItem first = resolvedItems.get(0);
        exist.setMsgType(first.getMsgType());
        exist.setContent(first.getContent());
        exist.setMaterialId(dto.getItems().get(0).getMaterialId());
        exist.setStatus(dto.getStatus());
        wxNewCustomerReplyTaskMapper.updateById(exist);

        // 删除旧消息项并重新保存
        wxNewCustomerReplyTaskItemMapper.physicalDeleteByTaskId(taskId);
        saveItems(taskId, resolvedItems, dto.getItems());
    }

    @Override
    public PageResult<WxNewCustomerReplyTask> pageTasks(PageQuery query) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(com.example.admin.common.result.ResultCode.UNAUTHORIZED);
        }

        LambdaQueryWrapper<WxNewCustomerReplyTask> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(WxNewCustomerReplyTask::getUserId, userId);
        if (StrUtil.isNotBlank(query.getKeyword())) {
            wrapper.like(WxNewCustomerReplyTask::getName, query.getKeyword());
        }
        wrapper.orderByDesc(WxNewCustomerReplyTask::getCreateTime);

        IPage<WxNewCustomerReplyTask> page = new Page<>(query.getPageNum(), query.getPageSize());
        wxNewCustomerReplyTaskMapper.selectPage(page, wrapper);
        return PageResult.build(page);
    }

    @Override
    public WxNewCustomerReplyTaskDetailVO getTaskDetail(Long taskId) {
        Long userId = UserContext.getUserId();
        WxNewCustomerReplyTask task = getAndValidateTask(taskId, userId);

        WxNewCustomerReplyTaskDetailVO vo = new WxNewCustomerReplyTaskDetailVO();
        vo.setId(task.getId());
        vo.setUserId(task.getUserId());
        vo.setAppId(task.getAppId());
        vo.setOwnerWxid(task.getOwnerWxid());
        vo.setName(task.getName());
        vo.setIntervalSeconds(task.getIntervalSeconds());
        vo.setEffectStartTime(task.getEffectStartTime());
        vo.setEffectEndTime(task.getEffectEndTime());
        vo.setStatus(task.getStatus());
        vo.setCreateTime(task.getCreateTime());
        vo.setUpdateTime(task.getUpdateTime());

        List<WxNewCustomerReplyTaskItem> items = wxNewCustomerReplyTaskItemMapper.selectByTaskId(taskId);
        List<WxNewCustomerReplyTaskItemDTO> itemDtos = items.stream().map(this::convertItemToDto).collect(Collectors.toList());
        vo.setItems(itemDtos);
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteTask(Long taskId) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(com.example.admin.common.result.ResultCode.UNAUTHORIZED);
        }

        wxNewCustomerReplyTaskItemMapper.physicalDeleteByTaskId(taskId);
        int rows = wxNewCustomerReplyTaskMapper.physicalDeleteById(taskId, userId);
        if (rows == 0) {
            throw new BusinessException("任务不存在或无权删除");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void toggleStatus(Long taskId, Integer status) {
        Long userId = UserContext.getUserId();
        WxNewCustomerReplyTask task = getAndValidateTask(taskId, userId);
        if (!STATUS_ENABLED.equals(status) && !STATUS_DISABLED.equals(status)) {
            throw new BusinessException("状态值非法");
        }
        task.setStatus(status);
        wxNewCustomerReplyTaskMapper.updateById(task);
    }

    @Override
    public PageResult<WxNewCustomerReplyRecord> pageRecords(WxNewCustomerReplyRecordQueryDTO query) {
        Long userId = UserContext.getUserId();
        if (userId == null) {
            throw new BusinessException(com.example.admin.common.result.ResultCode.UNAUTHORIZED);
        }

        LambdaQueryWrapper<WxNewCustomerReplyRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(WxNewCustomerReplyRecord::getUserId, userId);
        if (query.getTaskId() != null) {
            wrapper.eq(WxNewCustomerReplyRecord::getTaskId, query.getTaskId());
        }
        if (StrUtil.isNotBlank(query.getNewFriendWxid())) {
            wrapper.like(WxNewCustomerReplyRecord::getNewFriendWxid, query.getNewFriendWxid());
        }
        if (query.getAgreeStatus() != null) {
            wrapper.eq(WxNewCustomerReplyRecord::getAgreeStatus, query.getAgreeStatus());
        }
        wrapper.orderByDesc(WxNewCustomerReplyRecord::getCreateTime);

        IPage<WxNewCustomerReplyRecord> page = new Page<>(query.getPageNum(), query.getPageSize());
        wxNewCustomerReplyRecordMapper.selectPage(page, wrapper);
        return PageResult.build(page);
    }

    @EventListener
    @Async("wxNewCustomerReplyTaskExecutor")
    public void onWxNewCustomerReceived(WxNewCustomerReceivedEvent event) {
        try {
            handleNewCustomerReceived(event.getAppId(), event.getOwnerWxid(),
                    event.getNewFriendWxid(), event.getEncryptUserName(),
                    event.getTicket(), event.getScene(), event.getContactData());
        } catch (Exception e) {
            log.error("处理新客户好友申请事件异常：appId={}，newFriendWxid={}",
                    event.getAppId(), event.getNewFriendWxid(), e);
        }
    }

    @Override
    public void handleNewCustomerReceived(String appId, String ownerWxid, String newFriendWxid,
                                          String encryptUserName, String ticket, Integer scene,
                                          Map<String, Object> contactData) {
        if (StrUtil.isBlank(appId) || StrUtil.isBlank(ownerWxid)
                || StrUtil.isBlank(newFriendWxid) || StrUtil.isBlank(encryptUserName)) {
            log.warn("新客户好友申请参数不完整：appId={}，ownerWxid={}，newFriendWxid={}，encryptUserName={}",
                    appId, ownerWxid, newFriendWxid, encryptUserName);
            return;
        }

        // 只处理好友申请（EncryptUserName 带 @stranger）
        if (!encryptUserName.contains("@stranger")) {
            log.debug("非好友申请回调，跳过新客户应答：appId={}，newFriendWxid={}", appId, newFriendWxid);
            return;
        }

        if (StrUtil.isBlank(ticket) || !ticket.contains("@stranger")) {
            log.warn("新客户好友申请缺少有效 ticket(v4)，无法同意：appId={}，newFriendWxid={}", appId, newFriendWxid);
            return;
        }

        // 查询该账号下所有开启的任务（以 appId 为准，避免回调 Wxid 与本地不一致导致漏触发）
        LambdaQueryWrapper<WxNewCustomerReplyTask> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(WxNewCustomerReplyTask::getAppId, appId)
                .eq(WxNewCustomerReplyTask::getStatus, STATUS_ENABLED)
                .eq(WxNewCustomerReplyTask::getDeleted, CommonConstant.DELETED_NO)
                .orderByAsc(WxNewCustomerReplyTask::getCreateTime);
        List<WxNewCustomerReplyTask> tasks = wxNewCustomerReplyTaskMapper.selectList(wrapper);
        if (tasks.isEmpty()) {
            log.debug("账号未开启新客户应答任务：appId={}，ownerWxid={}", appId, ownerWxid);
            return;
        }

        // 获取账号与用户 Token
        WxAccount account = getAccountByAppId(appId);
        if (account == null) {
            log.warn("新客户应答未找到对应账号：appId={}", appId);
            return;
        }
        User user = userMapper.selectById(account.getUserId());
        if (user == null || StrUtil.isBlank(user.getToken())) {
            log.warn("新客户应答用户未设置 Token：userId={}", account.getUserId());
            return;
        }

        // 当前仅由第一个匹配任务负责同意好友并发送该任务下的全部消息
        WxNewCustomerReplyTask task = tasks.get(0);
        Long userId = task.getUserId();

        // 分时段校验
        if (!isInEffectTime(task)) {
            log.info("当前不在任务生效时段内，跳过：appId={}，taskId={}，effectStart={}，effectEnd={}",
                    appId, task.getId(), task.getEffectStartTime(), task.getEffectEndTime());
            return;
        }

        // 初始化执行记录
        WxNewCustomerReplyRecord record = new WxNewCustomerReplyRecord();
        record.setTaskId(task.getId());
        record.setAppId(appId);
        record.setOwnerWxid(ownerWxid);
        record.setNewFriendWxid(newFriendWxid);
        record.setNickName(extractNickName(contactData));
        record.setEncryptUserName(encryptUserName);
        record.setAgreeStatus(AGREE_STATUS_FAIL);
        record.setAgreeMsg("");
        record.setItemResults("[]");
        record.setSuccessCount(0);
        record.setFailCount(0);
        record.setUserId(userId);
        wxNewCustomerReplyRecordMapper.insert(record);

        // 调用同意添加好友接口（v3=encryptusername, v4=ticket, option=3）
        int agreeScene = scene == null ? 15 : scene;
        String agreeMsg;
        boolean agreed = agreeAddContacts(appId, encryptUserName, ticket, agreeScene, user.getToken());
        if (agreed) {
            agreeMsg = "同意好友申请成功";
            record.setAgreeStatus(AGREE_STATUS_SUCCESS);
            log.info("已同意好友申请：appId={}，newFriendWxid={}，scene={}", appId, newFriendWxid, agreeScene);
        } else {
            agreeMsg = "同意好友申请失败";
            record.setAgreeMsg(agreeMsg);
            wxNewCustomerReplyRecordMapper.updateById(record);
            log.warn("同意添加好友失败，跳过发送欢迎消息：appId={}，newFriendWxid={}", appId, newFriendWxid);
            return;
        }
        record.setAgreeMsg(agreeMsg);
        wxNewCustomerReplyRecordMapper.updateById(record);

        // 同意好友后随机等待 5-8 秒再发消息
        int delay = ThreadLocalRandom.current().nextInt(5000, 8001);
        log.info("新客户应答将在 {}ms 后发送欢迎消息：appId={}，newFriendWxid={}", delay, appId, newFriendWxid);
        try {
            Thread.sleep(delay);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("新客户应答发送延迟被中断");
            return;
        }

        // 查询消息项并依次发送
        List<WxNewCustomerReplyTaskItem> items = wxNewCustomerReplyTaskItemMapper.selectByTaskId(task.getId());
        if (items.isEmpty()) {
            log.warn("任务未配置消息项：taskId={}", task.getId());
            return;
        }

        int intervalSeconds = task.getIntervalSeconds() == null ? 0 : task.getIntervalSeconds();
        int successCount = 0;
        int failCount = 0;
        JSONArray itemResults = new JSONArray();

        try {
            UserContext.setUser(userId, "");
            for (int i = 0; i < items.size(); i++) {
                WxNewCustomerReplyTaskItem item = items.get(i);
                JSONObject result = new JSONObject();
                result.put("sortOrder", item.getSortOrder());
                result.put("msgType", item.getMsgType());

                String rawContent = item.getContent();
                String replacedContent = replaceVariables(rawContent, newFriendWxid, contactData);

                boolean success;
                String errorMsg = null;
                try {
                    success = materialSendHelper.send(appId, newFriendWxid, item.getMsgType(), replacedContent);
                    if (!success) {
                        errorMsg = "发送失败";
                    }
                } catch (Exception e) {
                    success = false;
                    errorMsg = e.getMessage();
                    log.error("新客户欢迎消息发送异常：appId={}，toWxid={}，taskId={}，itemId={}",
                            appId, newFriendWxid, task.getId(), item.getId(), e);
                }

                result.put("success", success);
                result.put("errorMsg", errorMsg);
                itemResults.add(result);

                if (success) {
                    successCount++;
                    log.info("新客户欢迎消息发送成功：appId={}，toWxid={}，taskId={}，itemId={}",
                            appId, newFriendWxid, task.getId(), item.getId());
                } else {
                    failCount++;
                    log.warn("新客户欢迎消息发送失败：appId={}，toWxid={}，taskId={}，itemId={}，error={}",
                            appId, newFriendWxid, task.getId(), item.getId(), errorMsg);
                }

                // 消息项之间按任务配置间隔，最后一条不等待
                if (i < items.size() - 1 && intervalSeconds > 0) {
                    try {
                        Thread.sleep(intervalSeconds * 1000L);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        log.warn("新客户应答消息项间隔等待被中断");
                        break;
                    }
                }
            }
        } finally {
            UserContext.clear();
        }

        record.setItemResults(itemResults.toJSONString());
        record.setSuccessCount(successCount);
        record.setFailCount(failCount);
        wxNewCustomerReplyRecordMapper.updateById(record);

        log.info("新客户应答执行完成：taskId={}，newFriendWxid={}，success={}，fail={}",
                task.getId(), newFriendWxid, successCount, failCount);
    }

    /**
     * 调用第三方同意添加好友接口
     * <p>
     * POST /finder/v2/api/contacts/addContacts
     * body: appId, scene, content, v3(encryptusername), v4(ticket), option=3(同意)
     */
    private boolean agreeAddContacts(String appId, String encryptUserName, String ticket,
                                     int scene, String token) {
        try {
            String url = WX_API_BASE + API_ADD_CONTACTS;
            Map<String, String> headers = new HashMap<>(2);
            headers.put("X-finder-TOKEN", token);

            Map<String, Object> body = new HashMap<>(8);
            body.put("appId", appId);
            body.put("scene", scene);
            body.put("content", "");
            body.put("v3", cleanBackticks(encryptUserName));
            body.put("v4", cleanBackticks(ticket));
            body.put("option", 3);

            String response = HttpClientUtil.postJson(url, body, headers);
            log.info("同意添加好友响应：appId={}，scene={}，response={}", appId, scene, response);

            if (StrUtil.isBlank(response)) {
                return false;
            }

            try {
                Map<String, Object> result = JSON.parseObject(response, new TypeReference<Map<String, Object>>() {});
                Object statusObj = result.get("status");
                if (statusObj != null) {
                    int status = Integer.parseInt(statusObj.toString());
                    if (status != 0) {
                        log.warn("同意添加好友接口返回非成功状态：status={}，response={}", status, response);
                        return false;
                    }
                }
            } catch (Exception e) {
                log.debug("同意添加好友响应非标准 JSON，按成功处理：{}", e.getMessage());
            }
            return true;
        } catch (Exception e) {
            log.error("同意添加好友接口调用异常：appId={}", appId, e);
            return false;
        }
    }

    /**
     * 变量替换：{{昵称}}、{{wxid}}、{{时间}}、{{备注}}
     */
    private String replaceVariables(String content, String newFriendWxid, Map<String, Object> contactData) {
        if (StrUtil.isBlank(content)) {
            return content;
        }
        String result = content;
        result = result.replace("{{wxid}}", StrUtil.blankToDefault(newFriendWxid, ""));
        result = result.replace("{{昵称}}", StrUtil.blankToDefault(extractNickName(contactData), ""));
        result = result.replace("{{备注}}", StrUtil.blankToDefault(extractRemark(contactData), ""));
        result = result.replace("{{时间}}", LocalDateTime.now().format(DATE_TIME_FORMATTER));
        return result;
    }

    /**
     * 判断是否处于任务生效时段内
     */
    private boolean isInEffectTime(WxNewCustomerReplyTask task) {
        String start = task.getEffectStartTime();
        String end = task.getEffectEndTime();
        if (StrUtil.isBlank(start) && StrUtil.isBlank(end)) {
            return true;
        }

        LocalTime now = LocalTime.now();
        try {
            if (StrUtil.isNotBlank(start) && StrUtil.isNotBlank(end)) {
                LocalTime startTime = LocalTime.parse(start, TIME_FORMATTER);
                LocalTime endTime = LocalTime.parse(end, TIME_FORMATTER);
                if (startTime.isBefore(endTime) || startTime.equals(endTime)) {
                    return !now.isBefore(startTime) && !now.isAfter(endTime);
                } else {
                    // 跨天时段
                    return !now.isBefore(startTime) || !now.isAfter(endTime);
                }
            } else if (StrUtil.isNotBlank(start)) {
                LocalTime startTime = LocalTime.parse(start, TIME_FORMATTER);
                return !now.isBefore(startTime);
            } else {
                LocalTime endTime = LocalTime.parse(end, TIME_FORMATTER);
                return !now.isAfter(endTime);
            }
        } catch (Exception e) {
            log.warn("任务生效时间格式错误，按不限时处理：start={}，end={}", start, end);
            return true;
        }
    }

    private List<ResolvedItem> resolveItems(Long userId, List<WxNewCustomerReplyTaskItemDTO> itemDtos) {
        List<ResolvedItem> list = new ArrayList<>(itemDtos.size());
        for (WxNewCustomerReplyTaskItemDTO item : itemDtos) {
            if (item.getMsgType() == null) {
                throw new BusinessException("消息类型不能为空");
            }
            MaterialContent materialContent = resolveMaterial(userId, item.getMaterialId(), item.getContent());
            list.add(new ResolvedItem(item.getSortOrder(), materialContent.getMsgType(), materialContent.getContent()));
        }
        list.sort((a, b) -> {
            int sortCompare = Integer.compare(
                    a.getSortOrder() == null ? 0 : a.getSortOrder(),
                    b.getSortOrder() == null ? 0 : b.getSortOrder());
            return sortCompare;
        });
        return list;
    }

    private void saveItems(Long taskId, List<ResolvedItem> resolvedItems, List<WxNewCustomerReplyTaskItemDTO> itemDtos) {
        for (int i = 0; i < resolvedItems.size(); i++) {
            ResolvedItem resolved = resolvedItems.get(i);
            WxNewCustomerReplyTaskItemDTO dto = itemDtos.get(i);
            WxNewCustomerReplyTaskItem item = new WxNewCustomerReplyTaskItem();
            item.setTaskId(taskId);
            item.setSortOrder(resolved.getSortOrder());
            item.setMsgType(resolved.getMsgType());
            item.setContent(resolved.getContent());
            item.setMaterialId(dto.getMaterialId());
            wxNewCustomerReplyTaskItemMapper.insert(item);
        }
    }

    private WxNewCustomerReplyTaskItemDTO convertItemToDto(WxNewCustomerReplyTaskItem item) {
        WxNewCustomerReplyTaskItemDTO dto = new WxNewCustomerReplyTaskItemDTO();
        dto.setId(item.getId());
        dto.setSortOrder(item.getSortOrder());
        dto.setMsgType(item.getMsgType());
        dto.setContent(item.getContent());
        dto.setMaterialId(item.getMaterialId());
        return dto;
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

    private WxAccount getAccountByAppId(String appId) {
        LambdaQueryWrapper<WxAccount> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(WxAccount::getAppId, appId)
                .eq(WxAccount::getDeleted, 0)
                .last("LIMIT 1");
        return wxAccountMapper.selectOne(wrapper);
    }

    private WxNewCustomerReplyTask getAndValidateTask(Long taskId, Long userId) {
        if (userId == null) {
            throw new BusinessException(com.example.admin.common.result.ResultCode.UNAUTHORIZED);
        }
        LambdaQueryWrapper<WxNewCustomerReplyTask> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(WxNewCustomerReplyTask::getId, taskId);
        wrapper.eq(WxNewCustomerReplyTask::getUserId, userId);
        WxNewCustomerReplyTask task = wxNewCustomerReplyTaskMapper.selectOne(wrapper);
        if (task == null) {
            throw new BusinessException("任务不存在或无权访问");
        }
        return task;
    }

    private String extractNickName(Map<String, Object> contactData) {
        if (contactData == null) {
            return null;
        }
        Object nickName = contactData.get("NickName");
        if (nickName instanceof String && StrUtil.isNotBlank((String) nickName)) {
            return ((String) nickName).trim();
        }
        return extractStringString(contactData, "NickName");
    }

    private String extractRemark(Map<String, Object> contactData) {
        if (contactData == null) {
            return null;
        }
        Object remark = contactData.get("Remark");
        if (remark instanceof String && StrUtil.isNotBlank((String) remark)) {
            return ((String) remark).trim();
        }
        return extractStringString(contactData, "Remark");
    }

    private String extractStringString(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value instanceof Map) {
            @SuppressWarnings("unchecked")
            Map<String, Object> inner = (Map<String, Object>) value;
            Object stringValue = inner.get("string");
            if (stringValue != null) {
                return stringValue.toString().trim();
            }
        }
        return null;
    }

    private String cleanBackticks(String value) {
        if (StrUtil.isBlank(value)) {
            return value;
        }
        String str = value.trim();
        if (str.startsWith("`") && str.endsWith("`")) {
            return str.substring(1, str.length() - 1).trim();
        }
        return str;
    }

    private Integer defaultIntervalSeconds(Integer intervalSeconds) {
        return intervalSeconds == null ? 0 : intervalSeconds;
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

    private static class ResolvedItem {
        private final Integer sortOrder;
        private final Integer msgType;
        private final String content;

        ResolvedItem(Integer sortOrder, Integer msgType, String content) {
            this.sortOrder = sortOrder;
            this.msgType = msgType;
            this.content = content;
        }

        Integer getSortOrder() {
            return sortOrder;
        }

        Integer getMsgType() {
            return msgType;
        }

        String getContent() {
            return content;
        }
    }
}
