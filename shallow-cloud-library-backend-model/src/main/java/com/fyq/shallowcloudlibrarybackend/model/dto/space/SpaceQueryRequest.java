package com.fyq.shallowcloudlibrarybackend.model.dto.space;

import com.fyq.shallowcloudlibrarybackend.common.PageRequest;
import java.io.Serializable;
import lombok.Data;

/**
 * 空间查询请求
 *
 * @author <a href="https://github.com/Fyongquan">FuYongquan</a>
 * @version 1.0.0
 */
@Data
public class SpaceQueryRequest extends PageRequest implements Serializable {

    private static final long serialVersionUID = -1L;

    private Long id;

    private String spaceName;

    private Integer spaceLevel;

    private Integer spaceType;

    private Long userId;
}
