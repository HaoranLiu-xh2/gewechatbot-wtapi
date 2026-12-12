package com.example.admin.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 新客户应答任务消息项实体类
 *
 * @author example
 */
@Data
@TableName("wx_new_customer_reply_task_item")
public class WxNewCustomerReplyTaskItem implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键 ID
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /**
     * 所属任务 ID
     */
    private Long taskId;

    /**
     * 消息项排序，越小越靠前
     */
    private Integer sortOrder;

    /**
     * 回复消息类型：1-图片，2-文本，3-小程序，4-视频，5-链接，6-文件
     */
    private Integer msgType;

    /**
     * 回复内容（文本直接存，素材存素材的 content JSON）
     */
    private String content;

    /**
     * 关联素材库 ID
     */
    private Long materialId;

    /**
     * 创建时间
     */
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /**
     * 更新时间
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /**
     * 逻辑删除字段：0-未删除，1-已删除
     */
    @TableLogic(value = "0", delval = "1")
    private Integer deleted;
}
