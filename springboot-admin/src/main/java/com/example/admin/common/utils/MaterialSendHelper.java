package com.example.admin.common.utils;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import com.example.admin.common.exception.BusinessException;
import com.example.admin.dto.WxSendFileDTO;
import com.example.admin.dto.WxSendImageDTO;
import com.example.admin.dto.WxSendTextDTO;
import com.example.admin.dto.WxSendVideoDTO;
import com.example.admin.service.WxMessageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 素材消息发送工具类
 * <p>
 * 统一封装文本、图片、视频、文件、链接素材的发送逻辑，供群发任务、关键字回复等模块复用。
 *
 * @author example
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MaterialSendHelper {

    private static final int MATERIAL_TYPE_IMAGE = 1;
    private static final int MATERIAL_TYPE_TEXT = 2;
    private static final int MATERIAL_TYPE_MINI_APP = 3;
    private static final int MATERIAL_TYPE_VIDEO = 4;
    private static final int MATERIAL_TYPE_LINK = 5;
    private static final int MATERIAL_TYPE_FILE = 6;

    private final WxMessageService wxMessageService;

    /**
     * 根据素材类型发送消息
     *
     * @param appId   微信应用 ID
     * @param toWxid  接收方 wxid
     * @param msgType 消息类型
     * @param content 素材内容（文本/JSON）
     * @return 是否发送成功
     */
    public boolean send(String appId, String toWxid, Integer msgType, String content) {
        try {
            if (msgType == null) {
                msgType = MATERIAL_TYPE_TEXT;
            }
            switch (msgType) {
                case MATERIAL_TYPE_IMAGE:
                    sendImage(appId, toWxid, content);
                    break;
                case MATERIAL_TYPE_VIDEO:
                    sendVideo(appId, toWxid, content);
                    break;
                case MATERIAL_TYPE_FILE:
                    sendFile(appId, toWxid, content);
                    break;
                case MATERIAL_TYPE_TEXT:
                case MATERIAL_TYPE_LINK:
                    sendText(appId, toWxid, msgType, content);
                    break;
                case MATERIAL_TYPE_MINI_APP:
                    throw new BusinessException("小程序素材暂不支持发送");
                default:
                    sendText(appId, toWxid, msgType, content);
                    break;
            }
            return true;
        } catch (Exception e) {
            log.error("素材消息发送失败：appId={}，toWxid={}，msgType={}，原因={}", appId, toWxid, msgType, e.getMessage(), e);
            return false;
        }
    }

    private void sendText(String appId, String toWxid, Integer msgType, String content) {
        String text;
        if (MATERIAL_TYPE_LINK == msgType) {
            text = parseLinkContent(content);
        } else {
            text = parseTextContent(content);
        }
        WxSendTextDTO dto = new WxSendTextDTO();
        dto.setAppId(appId);
        dto.setToWxid(toWxid);
        dto.setContent(text);
        wxMessageService.sendTextMessage(dto);
    }

    private void sendImage(String appId, String toWxid, String content) {
        String imgUrl = parseMediaUrl(content, "imgUrl", "imageUrl", "url");
        WxSendImageDTO dto = new WxSendImageDTO();
        dto.setAppId(appId);
        dto.setToWxid(toWxid);
        dto.setImgUrl(imgUrl);
        wxMessageService.sendImageMessage(dto);
    }

    private void sendVideo(String appId, String toWxid, String content) {
        JSONObject json = parseJsonObject(content);
        String videoUrl = parseMediaUrl(content, "videoUrl", "url");
        String thumbUrl = json != null ? json.getString("thumbUrl") : null;
        Integer videoDuration = json != null ? json.getInteger("videoDuration") : null;
        if (videoDuration == null) {
            videoDuration = 0;
        }
        WxSendVideoDTO dto = new WxSendVideoDTO();
        dto.setAppId(appId);
        dto.setToWxid(toWxid);
        dto.setVideoUrl(videoUrl);
        dto.setThumbUrl(thumbUrl);
        dto.setVideoDuration(videoDuration);
        wxMessageService.sendVideoMessage(dto);
    }

    private void sendFile(String appId, String toWxid, String content) {
        JSONObject json = parseJsonObject(content);
        String fileUrl = parseMediaUrl(content, "fileUrl", "url");
        String fileName = json != null ? json.getString("fileName") : null;
        if (StrUtil.isBlank(fileName)) {
            fileName = "文件";
        }
        WxSendFileDTO dto = new WxSendFileDTO();
        dto.setAppId(appId);
        dto.setToWxid(toWxid);
        dto.setFileName(fileName);
        dto.setFileUrl(fileUrl);
        wxMessageService.sendFileMessage(dto);
    }

    private String parseTextContent(String content) {
        JSONObject json = parseJsonObject(content);
        if (json != null) {
            String text = json.getString("text");
            if (StrUtil.isNotBlank(text)) {
                return text;
            }
        }
        return content;
    }

    private String parseLinkContent(String content) {
        JSONObject json = parseJsonObject(content);
        if (json == null) {
            return content;
        }
        String title = json.getString("title");
        String url = json.getString("url");
        String desc = json.getString("desc");
        StringBuilder sb = new StringBuilder();
        if (StrUtil.isNotBlank(title)) {
            sb.append(title);
        }
        if (StrUtil.isNotBlank(desc)) {
            if (sb.length() > 0) {
                sb.append("\n");
            }
            sb.append(desc);
        }
        if (StrUtil.isNotBlank(url)) {
            if (sb.length() > 0) {
                sb.append("\n");
            }
            sb.append(url);
        }
        return sb.length() > 0 ? sb.toString() : content;
    }

    private String parseMediaUrl(String content, String... keys) {
        JSONObject json = parseJsonObject(content);
        if (json == null) {
            throw new BusinessException("素材内容不是合法的 JSON");
        }
        for (String key : keys) {
            String value = json.getString(key);
            if (StrUtil.isNotBlank(value)) {
                return value;
            }
        }
        throw new BusinessException("素材内容中缺少媒体 URL 字段");
    }

    private JSONObject parseJsonObject(String content) {
        if (StrUtil.isBlank(content)) {
            return null;
        }
        try {
            return JSON.parseObject(content);
        } catch (Exception e) {
            return null;
        }
    }
}
