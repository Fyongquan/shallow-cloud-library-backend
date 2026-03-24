package com.fyq.shallowcloudlibrarybackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fyq.shallowcloudlibrarybackend.model.entity.PictureCommentThumb;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface PictureCommentThumbMapper extends BaseMapper<PictureCommentThumb> {

    @Select("select id, userId, commentId, createTime, updateTime, isDelete " +
            "from picture_comment_thumb where userId = #{userId} and commentId = #{commentId} limit 1")
    PictureCommentThumb selectAnyByUserIdAndCommentId(@Param("userId") Long userId, @Param("commentId") Long commentId);

    @Update("update picture_comment_thumb set isDelete = 0, updateTime = now() where id = #{id} and isDelete = 1")
    int recoverById(@Param("id") Long id);
}
