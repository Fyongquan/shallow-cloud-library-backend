package com.fyq.shallowcloudlibrarybackend.model.dto.space.analyze;

import java.io.Serializable;
import lombok.Data;

/**
 * 通用空间分析请求
 */
@Data
public class SpaceAnalyzeRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 空间 id
     */
    private Long spaceId;

    /**
     * 是否分析公共图库
     */
    private boolean queryPublic;

    /**
     * 是否分析全部空间
     */
    private boolean queryAll;
}
