package com.example.admin.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 新客户应答任务实体类
 *
 * @author example
 */
@Data
@TableName("wx_new_customer_reply_task")
public class WxNewCustomerReplyTask implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键 ID（序列化为字符串，防止前端精度丢失）
     */
    @TableId(value = "id", type = IdType.ASSIGN_ID)
    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    /**
     * 所属系统用户 ID
     */
    private Long userId;

    /**
     * 微信应用 ID
     */
    private String appId;

    /**
     * 当前登录微信的 wxid
     */
    private String ownerWxid;

    /**
     * 任务名称
     */
    private String name;

    /**
     * 多条消息之间的间隔秒数
     */
    private Integer intervalSeconds;

    /**
     * 生效开始时间（HH:mm:ss），为空表示不限制
     */
    private String effectStartTime;

    /**
     * 生效结束时间（HH:mm:ss），为空表示不限制
     */
    private String effectEndTime;

    /**
     * 回复消息类型：1-图片，2-文本，3-小程序，4-视频，5-链接，6-文件（兼容旧单条任务）
     */
    private Integer msgType;

    /**
     * 回复内容（兼容旧单条任务）
     */
    private String content;

    /**
     * 关联素材库 ID（兼容旧单条任务）
     */
    private Long materialId;

    /**
     * 状态：0-关闭，1-开启
     */
    private Integer status;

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
