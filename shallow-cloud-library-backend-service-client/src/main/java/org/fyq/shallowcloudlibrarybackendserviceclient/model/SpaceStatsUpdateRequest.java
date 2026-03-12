package org.fyq.shallowcloudlibrarybackendserviceclient.model;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

@Data
public class SpaceStatsUpdateRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long spaceId;

    private Long totalSize;

    private Long totalCount;
}
