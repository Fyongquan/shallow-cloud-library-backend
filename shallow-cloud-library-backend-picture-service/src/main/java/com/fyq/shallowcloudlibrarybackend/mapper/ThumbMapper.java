package com.fyq.shallowcloudlibrarybackend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.fyq.shallowcloudlibrarybackend.model.entity.Thumb;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

public interface ThumbMapper extends BaseMapper<Thumb> {

    @Select("select id, userId, pictureId, createTime, updateTime, isDelete " +
            "from thumb where userId = #{userId} and pictureId = #{pictureId} limit 1")
    Thumb selectAnyByUserIdAndPictureId(@Param("userId") Long userId, @Param("pictureId") Long pictureId);

    @Update("update thumb set isDelete = 0, updateTime = now() where id = #{id} and isDelete = 1")
    int recoverById(@Param("id") Long id);
}
