package com.fyq.shallowcloudlibrarybackend.model.vo.space.analyze;

import java.io.Serializable;
import lombok.Data;

/**
 * 空间使用分析响应
 */
@Data
public class SpaceUsageAnalyzeResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long usedSize;

    private Long usedCount;

    private Long maxSize;

    private Long maxCount;

    private Double sizeUsageRatio;

    private Double countUsageRatio;
}
