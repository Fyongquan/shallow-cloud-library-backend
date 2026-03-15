package com.fyq.shallowcloudlibrarybackend.model.vo;

import lombok.Data;

import java.io.Serializable;

@Data
public class PictureInteractVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long pictureId;

    private Long thumbCount;

    private Boolean thumbed;

    private Long favorCount;

    private Boolean favored;

    private Long commentCount;
}
