package com.example.admin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 创建/编辑关键字回复任务请求参数
 *
 * @author example
 */
@Data
public class WxKeywordReplyTaskCreateDTO {

    /**
     * 任务名称
     */
    @NotBlank(message = "任务名称不能为空")
    private String name;

    /**
     * 微信应用 ID
     */
    @NotBlank(message = "请选择微信账号")
    private String appId;

    /**
     * 触发关键字
     */
    @NotBlank(message = "请输入触发关键字")
    private String keyword;

    /**
     * 匹配方式：1-包含，2-精确
     */
    @NotNull(message = "请选择匹配方式")
    private Integer matchType;

    /**
     * 回复内容（无素材时必填）
     */
    private String content;

    /**
     * 素材库 ID（优先于 content）
     */
    private Long materialId;

    /**
     * 状态：0-关闭，1-开启
     */
    @NotNull(message = "请选择任务状态")
    private Integer status;
}
