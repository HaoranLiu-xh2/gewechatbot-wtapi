package com.example.admin.dto;

import com.example.admin.common.page.PageQuery;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 新客户应答执行记录查询参数
 *
 * @author example
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class WxNewCustomerReplyRecordQueryDTO extends PageQuery {

    /**
     * 任务 ID
     */
    private Long taskId;

    /**
     * 新好友 wxid（模糊）
     */
    private String newFriendWxid;

    /**
     * 同意好友状态：0-失败，1-成功
     */
    private Integer agreeStatus;
}
