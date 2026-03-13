package com.fyq.shallowcloudlibrarybackend.model.dto.picture;

import lombok.Data;

import java.io.Serializable;

/**
 * PictureUploadRequest
 *
 * @author <a href="https://github.com/Fyongquan">FuYongquan</a>
 * @version 1.0.0
 */
@Data
public class PictureUploadRequest implements Serializable {

    private static final long serialVersionUID = -1L;

    /**
     * 图片id（用于修改）
     */
    private Long id;

    private Long spaceId;

    private String picName;

    private Boolean publishToPublic;

    /**
     * 图片地址
     */
    private String fileUrl;
}
