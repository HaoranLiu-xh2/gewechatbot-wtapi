package com.example.admin.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.admin.entity.WxNewCustomerReplyRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 新客户应答执行记录 Mapper 接口
 *
 * @author example
 */
@Mapper
public interface WxNewCustomerReplyRecordMapper extends BaseMapper<WxNewCustomerReplyRecord> {

    /**
     * 根据加密用户名查询已处理记录数（用于去重）
     *
     * @param appId           应用 ID
     * @param ownerWxid       当前登录微信 wxid
     * @param encryptUserName 好友申请 EncryptUserName
     * @return 记录数
     */
    long countByEncryptUserName(@Param("appId") String appId,
                                @Param("ownerWxid") String ownerWxid,
                                @Param("encryptUserName") String encryptUserName);
}
