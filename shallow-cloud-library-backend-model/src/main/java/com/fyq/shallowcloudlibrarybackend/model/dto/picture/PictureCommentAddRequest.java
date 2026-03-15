package com.fyq.shallowcloudlibrarybackend.model.dto.picture;

import lombok.Data;

import java.io.Serializable;

@Data
public class PictureCommentAddRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long pictureId;

    private String content;
}
