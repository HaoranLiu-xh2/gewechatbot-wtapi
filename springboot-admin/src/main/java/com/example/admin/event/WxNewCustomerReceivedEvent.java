package com.example.admin.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

import java.util.Map;

/**
 * 新客户好友申请事件
 * <p>
 * 在收到 AddMsg(MsgType=37) 好友申请回调后发布，
 * 由新客户应答任务模块异步处理：同意好友申请并发送欢迎消息。
 *
 * @author example
 */
@Getter
public class WxNewCustomerReceivedEvent extends ApplicationEvent {

    private final String appId;
    private final String ownerWxid;
    private final String newFriendWxid;
    /** v3：encryptusername */
    private final String encryptUserName;
    /** v4：ticket */
    private final String ticket;
    /** 好友申请来源 scene，如 6 */
    private final Integer scene;
    private final Map<String, Object> contactData;

    public WxNewCustomerReceivedEvent(Object source, String appId, String ownerWxid,
                                      String newFriendWxid, String encryptUserName,
                                      String ticket, Integer scene,
                                      Map<String, Object> contactData) {
        super(source);
        this.appId = appId;
        this.ownerWxid = ownerWxid;
        this.newFriendWxid = newFriendWxid;
        this.encryptUserName = encryptUserName;
        this.ticket = ticket;
        this.scene = scene;
        this.contactData = contactData;
    }
}
