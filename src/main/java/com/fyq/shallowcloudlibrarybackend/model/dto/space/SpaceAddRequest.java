package com.fyq.shallowcloudlibrarybackend.model.dto.space;

import java.io.Serializable;
import lombok.Data;

/**
 * 创建空间请求
 *
 * @author <a href="https://github.com/Fyongquan">FuYongquan</a>
 * @version 1.0.0
 */
@Data
public class SpaceAddRequest implements Serializable {

    private static final long serialVersionUID = -1L;

    private String spaceName;

    private Integer spaceLevel;

    private Integer spaceType;
}
