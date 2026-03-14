package com.fyq.shallowcloudlibrarybackend.model.dto.user;

import lombok.Data;

import java.io.Serializable;

/**
 * 普通用户更新个人资料请求
 */
@Data
public class UserProfileUpdateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 用户昵称
     */
    private String userName;

    /**
     * 用户头像
     */
    private String userAvatar;

    /**
     * 用户简介
     */
    private String userProfile;
}
