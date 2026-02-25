package com.fyq.shallowcloudlibrarybackend.model.dto.space.analyze;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 空间排行分析请求
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class SpaceRankAnalyzeRequest extends SpaceAnalyzeRequest {

    /**
     * 取前 N 条
     */
    private Integer topN = 10;
}
