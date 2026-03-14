package com.fyq.shallowcloudlibrarybackend.model.dto.picture;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 图片分享请求
 */
@Data
public class PictureShareRequest implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 图片 id
     */
    private Long pictureId;

    /**
     * 分享有效天数
     */
    private Integer expireDays;
}
