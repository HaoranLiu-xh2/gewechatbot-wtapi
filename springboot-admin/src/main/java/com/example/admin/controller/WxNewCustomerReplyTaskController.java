package com.example.admin.controller;

import com.example.admin.common.page.PageQuery;
import com.example.admin.common.page.PageResult;
import com.example.admin.common.result.Result;
import com.example.admin.dto.WxNewCustomerReplyRecordQueryDTO;
import com.example.admin.dto.WxNewCustomerReplyTaskCreateDTO;
import com.example.admin.entity.WxNewCustomerReplyRecord;
import com.example.admin.entity.WxNewCustomerReplyTask;
import com.example.admin.service.WxNewCustomerReplyTaskService;
import com.example.admin.vo.WxNewCustomerReplyTaskDetailVO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 新客户应答任务控制器
 *
 * @author example
 */
@RestController
@RequestMapping("/api/new-customer-reply-task")
@RequiredArgsConstructor
public class WxNewCustomerReplyTaskController {

    private final WxNewCustomerReplyTaskService wxNewCustomerReplyTaskService;

    /**
     * 创建新客户应答任务
     *
     * @param dto 任务参数
     * @return 任务 ID
     */
    @PostMapping
    public Result<Long> create(@Valid @RequestBody WxNewCustomerReplyTaskCreateDTO dto) {
        Long taskId = wxNewCustomerReplyTaskService.createTask(dto);
        return Result.success(taskId);
    }

    /**
     * 编辑新客户应答任务
     *
     * @param id  任务 ID
     * @param dto 任务参数
     * @return 操作结果
     */
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody WxNewCustomerReplyTaskCreateDTO dto) {
        wxNewCustomerReplyTaskService.updateTask(id, dto);
        return Result.success("编辑成功");
    }

    /**
     * 分页查询新客户应答任务列表
     *
     * @param query 分页参数
     * @return 任务列表
     */
    @GetMapping("/page")
    public Result<PageResult<WxNewCustomerReplyTask>> page(PageQuery query) {
        PageResult<WxNewCustomerReplyTask> result = wxNewCustomerReplyTaskService.pageTasks(query);
        return Result.success(result);
    }

    /**
     * 查询任务详情
     *
     * @param id 任务 ID
     * @return 任务详情
     */
    @GetMapping("/{id}")
    public Result<WxNewCustomerReplyTaskDetailVO> detail(@PathVariable Long id) {
        WxNewCustomerReplyTaskDetailVO task = wxNewCustomerReplyTaskService.getTaskDetail(id);
        return Result.success(task);
    }

    /**
     * 切换任务开启/关闭状态
     *
     * @param id     任务 ID
     * @param status 状态：0-关闭，1-开启
     * @return 操作结果
     */
    @PostMapping("/{id}/toggle")
    public Result<Void> toggle(@PathVariable Long id, @RequestParam @NotNull(message = "状态不能为空") Integer status) {
        wxNewCustomerReplyTaskService.toggleStatus(id, status);
        return Result.success("操作成功");
    }

    /**
     * 删除任务
     *
     * @param id 任务 ID
     * @return 操作结果
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        wxNewCustomerReplyTaskService.deleteTask(id);
        return Result.success("删除成功");
    }

    /**
     * 分页查询执行记录
     *
     * @param query 查询参数
     * @return 执行记录列表
     */
    @GetMapping("/record/page")
    public Result<PageResult<WxNewCustomerReplyRecord>> recordPage(WxNewCustomerReplyRecordQueryDTO query) {
        PageResult<WxNewCustomerReplyRecord> result = wxNewCustomerReplyTaskService.pageRecords(query);
        return Result.success(result);
    }
}
