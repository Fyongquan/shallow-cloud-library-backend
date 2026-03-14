package com.fyq.shallowcloudlibrarybackend.model.vo.space.analyze;

import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 空间分类分析响应
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SpaceCategoryAnalyzeResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    private String category;

    private Long count;

    private Long totalSize;
}
