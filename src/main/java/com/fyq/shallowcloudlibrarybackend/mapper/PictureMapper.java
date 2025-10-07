package com.fyq.shallowcloudlibrarybackend.mapper;

import com.fyq.shallowcloudlibrarybackend.model.entity.Picture;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
* @author 付yq
* @description 针对表【picture(图片)】的数据库操作Mapper
* @createDate 2025-10-07 20:45:26
* @Entity com.fyq.shallowcloudlibrarybackend.model.entity.Picture
*/
@Mapper
public interface PictureMapper extends BaseMapper<Picture> {

}




