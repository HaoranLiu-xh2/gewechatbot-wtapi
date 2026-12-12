package com.example.admin.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 关键字回复任务实体类
 *
 * @author example
 */
@Data
@TableName("wx_keyword_reply_task")
public class WxKeywordReplyTask implements Serializable {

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
     * 触发关键字
     */
    private String keyword;

    /**
     * 匹配方式：1-包含，2-精确
     */
    private Integer matchType;

    /**
     * 回复消息类型：1-文本，2-图片，3-小程序，4-视频，5-链接，6-文件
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
