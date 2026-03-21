package com.fyq.shallowcloudlibrarybackend.model.dto.user;

import lombok.Data;

import java.io.Serializable;

/**
 * 积分兑换会员请求
 */
@Data
public class VipScoreExchangeRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 套餐类型：MONTH / QUARTER / YEAR
     */
    private String packageType;
}
