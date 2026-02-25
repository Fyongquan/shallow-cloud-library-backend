package com.fyq.shallowcloudlibrarybackend.model.dto.space.analyze;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 空间用户上传行为分析请求
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class SpaceUserAnalyzeRequest extends SpaceAnalyzeRequest {

    /**
     * 指定用户 id
     */
    private Long userId;

    /**
     * 时间维度：day / week / month
     */
    private String timeDimension = "day";
}
