package com.fyq.shallowcloudlibrarybackend.model.dto.space;

import lombok.Data;

import java.io.Serializable;

/**
 * 空间升级请求
 */
@Data
public class SpaceUpgradeRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 空间 id
     */
    private Long id;

    /**
     * 目标空间等级，可选；为空时默认升一级
     */
    private Integer targetSpaceLevel;
}
