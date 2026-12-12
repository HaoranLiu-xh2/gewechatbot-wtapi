package com.example.admin.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.example.admin.entity.WxKeywordReplyTask;

/**
 * 关键字回复任务 Mapper 接口
 *
 * @author example
 */
@Mapper
public interface WxKeywordReplyTaskMapper extends BaseMapper<WxKeywordReplyTask> {

    /**
     * 物理删除任务
     *
     * @param id     任务 ID
     * @param userId 用户 ID（为空时管理员删除任意任务）
     * @return 影响行数
     */
    int physicalDeleteById(@Param("id") Long id, @Param("userId") Long userId);
}
