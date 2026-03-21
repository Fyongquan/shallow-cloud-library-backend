package com.fyq.shallowcloudlibrarybackend.model.vo;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 用户积分信息
 */
@Data
public class UserScoreInfoVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long userId;

    private Long userScore;

    private String userRole;

    private Date vipExpireTime;
}
