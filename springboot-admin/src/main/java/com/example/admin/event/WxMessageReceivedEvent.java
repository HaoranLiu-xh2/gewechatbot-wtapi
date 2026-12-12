package com.example.admin.event;

import lombok.Getter;
import org.springframework.context.ApplicationEvent;

/**
 * 微信消息接收事件
 * <p>
 * 在收到第三方回调消息并落库后发布，供关键字回复等模块异步处理。
 *
 * @author example
 */
@Getter
public class WxMessageReceivedEvent extends ApplicationEvent {

    private final String appId;
    private final String ownerWxid;
    private final String fromWxid;
    private final Integer msgType;
    private final String content;

    public WxMessageReceivedEvent(Object source, String appId, String ownerWxid,
                                  String fromWxid, Integer msgType, String content) {
        super(source);
        this.appId = appId;
        this.ownerWxid = ownerWxid;
        this.fromWxid = fromWxid;
        this.msgType = msgType;
        this.content = content;
    }
}
