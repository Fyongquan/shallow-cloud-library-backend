package com.fyq.shallowcloudlibrarybackend.model.vo.dashboard;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 图片服务平台统计结果（内部调用）
 */
@Data
public class PlatformPictureStatsVO implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 图片总数
     */
    private Long totalPictureCount;

    /**
     * 统计窗口内上传图片总数
     */
    private Long recentUploadCount;

    /**
     * 统计窗口内活跃上传用户数（按上传去重）
     */
    private Long recentActiveUserCount;

    /**
     * 日维度上传趋势
     */
    private List<PlatformOverviewDailyStatVO> dailyStats;
}
