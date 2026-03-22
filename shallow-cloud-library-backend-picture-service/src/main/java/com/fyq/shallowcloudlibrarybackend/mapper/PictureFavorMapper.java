package com.fyq.shallowcloudlibrarybackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fyq.shallowcloudlibrarybackend.model.entity.PictureFavor;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface PictureFavorMapper extends BaseMapper<PictureFavor> {

    @Select("select id, userId, pictureId, createTime, updateTime, isDelete " +
            "from picture_favor where userId = #{userId} and pictureId = #{pictureId} limit 1")
    PictureFavor selectAnyByUserIdAndPictureId(@Param("userId") Long userId, @Param("pictureId") Long pictureId);

    @Update("update picture_favor set isDelete = 0, updateTime = now() where id = #{id} and isDelete = 1")
    int recoverById(@Param("id") Long id);
}
