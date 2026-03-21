package com.fyq.shallowcloudlibrarybackend.model.dto.picture;

import lombok.Data;

import java.io.Serializable;

/**
 * 图片下载积分扣减请求
 */
@Data
public class PictureDownloadRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long pictureId;
}
