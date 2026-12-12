package com.example.admin.dto;

import java.util.List;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 创建/编辑新客户应答任务请求参数
 *
 * @author example
 */
@Data
public class WxNewCustomerReplyTaskCreateDTO {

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
     * 多条消息之间的间隔秒数（0 表示立即连续发送）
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
     * 回复消息项列表（至少填写一项）
     */
    @Valid
    @NotNull(message = "请至少配置一条回复消息")
    private List<WxNewCustomerReplyTaskItemDTO> items;

    /**
     * 状态：0-关闭，1-开启
     */
    @NotNull(message = "请选择任务状态")
    private Integer status;
}
