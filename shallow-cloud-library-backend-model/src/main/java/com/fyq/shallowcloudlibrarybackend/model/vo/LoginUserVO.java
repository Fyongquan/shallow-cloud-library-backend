package com.fyq.shallowcloudlibrarybackend.model.vo;

import lombok.Data;

import java.util.Date;

/**
 * 脱敏后的登录用户信息
 */
@Data
public class LoginUserVO {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String userAccount;

    private String userName;

    private String userAvatar;

    private String userProfile;

    private String userRole;

    private Date editTime;

    private Date createTime;

    private Date updateTime;

    private Date vipExpireTime;

    private String vipCode;

    private Long vipNumber;

    /**
     * 用户积分余额
     */
    private Long userScore;
}
