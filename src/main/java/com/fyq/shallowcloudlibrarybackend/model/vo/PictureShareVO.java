package com.fyq.shallowcloudlibrarybackend.model.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 图片分享视图
 */
@Data
public class PictureShareVO implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 图片 id
     */
    private Long pictureId;

    /**
     * 分享码
     */
    private String shareCode;

    /**
     * 分享路径
     */
    private String sharePath;

    /**
     * 过期时间
     */
    private Date expireTime;
}
