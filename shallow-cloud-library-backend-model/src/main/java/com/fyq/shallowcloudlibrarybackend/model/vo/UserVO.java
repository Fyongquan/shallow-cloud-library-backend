package com.fyq.shallowcloudlibrarybackend.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 用户信息（脱敏）
 */
@Data
public class UserVO implements Serializable {

    private static final long serialVersionUID = -1L;

    private Long id;

    private String userAccount;

    private String userName;

    private String userAvatar;

    private String userProfile;

    private String userRole;

    private Date createTime;

    private Date vipExpireTime;

    private String vipCode;

    private Long vipNumber;

    /**
     * 用户积分余额
     */
    private Long userScore;
}
