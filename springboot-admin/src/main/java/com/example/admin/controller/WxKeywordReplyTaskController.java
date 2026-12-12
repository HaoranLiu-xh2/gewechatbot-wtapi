package com.example.admin.controller;

import com.example.admin.common.page.PageQuery;
import com.example.admin.common.page.PageResult;
import com.example.admin.common.result.Result;
import com.example.admin.dto.WxKeywordReplyTaskCreateDTO;
import com.example.admin.entity.WxKeywordReplyTask;
import com.example.admin.service.WxKeywordReplyTaskService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * 关键字回复任务控制器
 *
 * @author example
 */
@RestController
@RequestMapping("/api/keyword-reply-task")
@RequiredArgsConstructor
public class WxKeywordReplyTaskController {

    private final WxKeywordReplyTaskService wxKeywordReplyTaskService;

    /**
     * 创建关键字回复任务
     *
     * @param dto 任务参数
     * @return 任务 ID
     */
    @PostMapping
    public Result<Long> create(@Valid @RequestBody WxKeywordReplyTaskCreateDTO dto) {
        Long taskId = wxKeywordReplyTaskService.createTask(dto);
        return Result.success(taskId);
    }

    /**
     * 编辑关键字回复任务
     *
     * @param id  任务 ID
     * @param dto 任务参数
     * @return 操作结果
     */
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody WxKeywordReplyTaskCreateDTO dto) {
        wxKeywordReplyTaskService.updateTask(id, dto);
        return Result.success("编辑成功");
    }

    /**
     * 分页查询关键字回复任务列表
     *
     * @param query 分页参数
     * @return 任务列表
     */
    @GetMapping("/page")
    public Result<PageResult<WxKeywordReplyTask>> page(PageQuery query) {
        PageResult<WxKeywordReplyTask> result = wxKeywordReplyTaskService.pageTasks(query);
        return Result.success(result);
    }

    /**
     * 查询任务详情
     *
     * @param id 任务 ID
     * @return 任务详情
     */
    @GetMapping("/{id}")
    public Result<WxKeywordReplyTask> detail(@PathVariable Long id) {
        WxKeywordReplyTask task = wxKeywordReplyTaskService.getTaskDetail(id);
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
        wxKeywordReplyTaskService.toggleStatus(id, status);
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
        wxKeywordReplyTaskService.deleteTask(id);
        return Result.success("删除成功");
    }
}
