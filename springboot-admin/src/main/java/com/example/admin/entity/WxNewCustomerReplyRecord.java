package com.example.admin.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 新客户应答执行记录实体类
 *
 * @author example
 */
@Data
@TableName("wx_new_customer_reply_record")
public class WxNewCustomerReplyRecord implements Serializable {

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
     * 新好友 wxid
     */
    private String newFriendWxid;

    /**
     * 新好友昵称
     */
    private String nickName;

    /**
     * 好友申请 EncryptUserName
     */
    private String encryptUserName;

    /**
     * 同意好友状态：0-失败，1-成功
     */
    private Integer agreeStatus;

    /**
     * 同意好友结果说明
     */
    private String agreeMsg;

    /**
     * 各消息项发送结果 JSON 数组
     */
    private String itemResults;

    /**
     * 发送成功条数
     */
    private Integer successCount;

    /**
     * 发送失败条数
     */
    private Integer failCount;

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
