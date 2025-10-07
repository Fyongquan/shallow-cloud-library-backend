package com.fyq.shallowcloudlibrarybackend.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.service.UserService;
import com.fyq.shallowcloudlibrarybackend.mapper.UserMapper;
import org.springframework.stereotype.Service;

/**
* @author 付yq
* @description 针对表【user(用户)】的数据库操作Service实现
* @createDate 2025-10-07 20:46:17
*/
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User>
    implements UserService{

}




