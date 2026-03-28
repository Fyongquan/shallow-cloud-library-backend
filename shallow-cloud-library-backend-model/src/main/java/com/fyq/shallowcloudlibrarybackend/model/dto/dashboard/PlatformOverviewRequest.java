package com.fyq.shallowcloudlibrarybackend.model.dto.dashboard;

import lombok.Data;

import java.io.Serializable;

/**
 * 平台总览查询参数
 */
@Data
public class PlatformOverviewRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 统计天数（默认 7）
     */
    private Integer days = 7;
}
