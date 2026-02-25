package com.fyq.shallowcloudlibrarybackend.model.vo.space.analyze;

import java.io.Serializable;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 空间用户上传行为分析响应
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SpaceUserAnalyzeResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    private String period;

    private Long count;
}
