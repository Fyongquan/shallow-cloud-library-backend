package com.fyq.shallowcloudlibrarybackend.model.vo.dashboard;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 管理员平台总览
 */
@Data
public class PlatformOverviewVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 用户总数
     */
    private Long totalUserCount;

    /**
     * 图片总数
     */
    private Long totalPictureCount;

    /**
     * 空间总数
     */
    private Long totalSpaceCount;

    /**
     * 统计窗口内新增用户数
     */
    private Long recentNewUserCount;

    /**
     * 统计窗口内上传图片数
     */
    private Long recentUploadCount;

    /**
     * 统计窗口内活跃上传用户数（按上传去重）
     */
    private Long recentActiveUserCount;

    /**
     * 日维度趋势
     */
    private List<PlatformOverviewDailyStatVO> dailyStats;
}
