package com.fyq.shallowcloudlibrarybackend.model.dto.user;

import lombok.Data;

import java.io.Serializable;

/**
 * UserLoginRequest
 *
 * @author <a href="https://github.com/Fyongquan">FuYongquan</a>
 * @version 1.0.0
 */
@Data
public class UserLoginRequest implements Serializable {
    private static final long serialVersionUID = -1L;

    /**
     * 账号
     */
    private String userAccount;

    /**
     * 密码
     */
    private String userPassword;
}