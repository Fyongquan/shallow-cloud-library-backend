package com.fyq.shallowcloudlibrarybackend.model.dto.file;

import lombok.Data;

import java.util.List;

/**
 * UploadPictureResult
 * 接收图片解析信息的包装类
 * @author <a href="https://github.com/Fyongquan">FuYongquan</a>
 * @version 1.0.0
 */
@Data
public class UploadPictureResult {

    /**
     * 图片地址
     */
    private String url;

    /**
     * 图片名称
     */
    private String picName;

    /**
     * 图片大小
     */
    private Long picSize;

    /**
     * 图片宽度
     */
    private int picWidth;

    /**
     * 图片高度
     */
    private int picHeight;

    /**
     * 图片比例
     */
    private Double picScale;

    /**
     * 图片格式
     */
    private String picFormat;

    private String picColor;

    private List<String> picColorPalette;
}
