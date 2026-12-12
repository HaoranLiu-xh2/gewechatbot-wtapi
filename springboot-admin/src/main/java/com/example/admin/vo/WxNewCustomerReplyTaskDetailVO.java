package com.example.admin.vo;

import com.example.admin.dto.WxNewCustomerReplyTaskItemDTO;
import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import com.fasterxml.jackson.databind.ser.std.ToStringSerializer;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 新客户应答任务详情 VO
 *
 * @author example
 */
@Data
public class WxNewCustomerReplyTaskDetailVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    private Long userId;

    private String appId;

    private String ownerWxid;

    private String name;

    private Integer intervalSeconds;

    private String effectStartTime;

    private String effectEndTime;

    private Integer status;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

    private List<WxNewCustomerReplyTaskItemDTO> items;
}
