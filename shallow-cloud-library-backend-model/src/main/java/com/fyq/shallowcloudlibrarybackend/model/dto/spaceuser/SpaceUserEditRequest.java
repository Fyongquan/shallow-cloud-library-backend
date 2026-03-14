package com.fyq.shallowcloudlibrarybackend.model.dto.spaceuser;

import java.io.Serializable;
import lombok.Data;

/**
 * 编辑空间成员请求
 */
@Data
public class SpaceUserEditRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String spaceRole;
}
