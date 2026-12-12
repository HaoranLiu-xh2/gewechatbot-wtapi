package com.example.admin.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 新客户应答任务消息项参数
 *
 * @author example
 */
@Data
public class WxNewCustomerReplyTaskItemDTO {

    /**
     * 消息项 ID（创建时为空，编辑时用于识别已有项）
     */
    private Long id;

    /**
     * 排序，越小越靠前
     */
    @NotNull(message = "消息排序不能为空")
    private Integer sortOrder;

    /**
     * 回复消息类型：1-图片，2-文本，3-小程序，4-视频，5-链接，6-文件
     */
    @NotNull(message = "请选择消息类型")
    private Integer msgType;

    /**
     * 回复内容（无素材时必填）
     */
    private String content;

    /**
     * 素材库 ID（优先于 content）
     */
    private Long materialId;
}
