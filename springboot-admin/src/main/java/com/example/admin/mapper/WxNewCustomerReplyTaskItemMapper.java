package com.example.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.admin.entity.WxNewCustomerReplyTaskItem;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 新客户应答任务消息项 Mapper 接口
 *
 * @author example
 */
@Mapper
public interface WxNewCustomerReplyTaskItemMapper extends BaseMapper<WxNewCustomerReplyTaskItem> {

    /**
     * 根据任务 ID 查询未删除的消息项，按排序升序
     *
     * @param taskId 任务 ID
     * @return 消息项列表
     */
    List<WxNewCustomerReplyTaskItem> selectByTaskId(@Param("taskId") Long taskId);

    /**
     * 根据任务 ID 物理删除消息项
     *
     * @param taskId 任务 ID
     * @return 影响行数
     */
    int physicalDeleteByTaskId(@Param("taskId") Long taskId);
}
