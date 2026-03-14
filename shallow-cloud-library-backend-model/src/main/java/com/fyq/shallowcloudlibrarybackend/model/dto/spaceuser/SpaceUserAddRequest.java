package com.fyq.shallowcloudlibrarybackend.model.dto.spaceuser;

import java.io.Serializable;
import lombok.Data;

/**
 * 创建空间成员请求
 */
@Data
public class SpaceUserAddRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long spaceId;

    private Long userId;

    private String spaceRole;
}
