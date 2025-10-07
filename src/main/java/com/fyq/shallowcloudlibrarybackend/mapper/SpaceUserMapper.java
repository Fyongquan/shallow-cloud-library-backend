package com.fyq.shallowcloudlibrarybackend.mapper;

import com.fyq.shallowcloudlibrarybackend.model.entity.SpaceUser;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
* @author 付yq
* @description 针对表【space_user(空间用户关联)】的数据库操作Mapper
* @createDate 2025-10-07 20:46:15
* @Entity com.fyq.shallowcloudlibrarybackend.model.entity.SpaceUser
*/
@Mapper
public interface SpaceUserMapper extends BaseMapper<SpaceUser> {

}




