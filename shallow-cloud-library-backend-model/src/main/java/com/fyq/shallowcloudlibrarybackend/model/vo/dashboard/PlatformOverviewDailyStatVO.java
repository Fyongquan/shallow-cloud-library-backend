package com.fyq.shallowcloudlibrarybackend.model.vo.dashboard;

import lombok.Data;

import java.io.Serializable;

/**
 * 平台日维度统计
 */
@Data
public class PlatformOverviewDailyStatVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 日期，格式：yyyy-MM-dd
     */
    private String day;

    /**
     * 当日新增用户数
     */
    private Long newUserCount;

    /**
     * 当日上传图片数
     */
    private Long uploadCount;

    /**
     * 当日上传活跃用户数（按上传去重）
     */
    private Long activeUserCount;
}
