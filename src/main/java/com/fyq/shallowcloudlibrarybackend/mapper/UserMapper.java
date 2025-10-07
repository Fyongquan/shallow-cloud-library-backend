package com.fyq.shallowcloudlibrarybackend.mapper;

import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
* @author 付yq
* @description 针对表【user(用户)】的数据库操作Mapper
* @createDate 2025-10-07 20:46:17
* @Entity com.fyq.shallowcloudlibrarybackend.model.entity.User
*/
@Mapper
public interface UserMapper extends BaseMapper<User> {

}




