package com.fyq.shallowcloudlibrarybackend.model.vo.space.analyze;

import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 空间标签分析响应
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SpaceTagAnalyzeResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    private String tag;

    private Long count;
}
