package org.fyq.shallowcloudlibrarybackendserviceclient.model;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

@Data
public class SpacePermissionListRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long userId;

    private String userRole;

    private Long spaceId;
}
