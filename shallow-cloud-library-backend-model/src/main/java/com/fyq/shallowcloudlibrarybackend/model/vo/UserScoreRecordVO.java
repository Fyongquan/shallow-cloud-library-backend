package com.fyq.shallowcloudlibrarybackend.model.vo;

import lombok.Data;

import java.io.Serializable;

/**
 * 用户积分流水视图
 */
@Data
public class UserScoreRecordVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Integer scoreChange;

    private Long scoreAfter;

    private String description;

    private String createTime;
}
