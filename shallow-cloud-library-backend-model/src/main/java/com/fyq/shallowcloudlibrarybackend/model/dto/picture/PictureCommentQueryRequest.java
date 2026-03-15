package com.fyq.shallowcloudlibrarybackend.model.dto.picture;

import com.fyq.shallowcloudlibrarybackend.common.PageRequest;
import lombok.Data;

import java.io.Serializable;

@Data
public class PictureCommentQueryRequest extends PageRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long pictureId;
}
