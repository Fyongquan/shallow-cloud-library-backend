package com.fyq.shallowcloudlibrarybackend.model.dto.spaceuser;

import java.io.Serializable;
import lombok.Data;

/**
 * 空间成员查询请求
 */
@Data
public class SpaceUserQueryRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long spaceId;

    private Long userId;

    private String spaceRole;
}
