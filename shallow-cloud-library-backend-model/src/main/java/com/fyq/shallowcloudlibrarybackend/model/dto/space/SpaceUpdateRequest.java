package com.fyq.shallowcloudlibrarybackend.model.dto.space;

import java.io.Serializable;
import lombok.Data;

/**
 * 更新空间请求
 *
 * @author <a href="https://github.com/Fyongquan">FuYongquan</a>
 * @version 1.0.0
 */
@Data
public class SpaceUpdateRequest implements Serializable {

    private static final long serialVersionUID = -1L;

    private Long id;

    private String spaceName;

    private Integer spaceLevel;

    private Long maxSize;

    private Long maxCount;
}
