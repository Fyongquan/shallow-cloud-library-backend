package com.fyq.shallowcloudlibrarybackend.model.dto.user;

import lombok.Data;

import java.io.Serializable;

/**
 * 会员兑换码配置
 */
@Data
public class VipCode implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 兑换码
     */
    private String code;

    /**
     * 是否已使用
     */
    private boolean hasUsed;
}
