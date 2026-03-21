package com.fyq.shallowcloudlibrarybackend.model.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 会员套餐信息
 */
@Data
public class VipPackageVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String packageType;

    private String packageName;

    private Integer monthCount;

    private Integer scoreCost;

    private String description;
}
