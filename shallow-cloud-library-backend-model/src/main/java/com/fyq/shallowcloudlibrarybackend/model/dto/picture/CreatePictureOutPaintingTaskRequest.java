package com.fyq.shallowcloudlibrarybackend.model.dto.picture;

import lombok.Data;

import java.io.Serializable;

/**
 * 创建图片扩图任务请求
 */
@Data
public class CreatePictureOutPaintingTaskRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 图片 id
     */
    private Long pictureId;

    /**
     * 扩图参数
     */
    private Parameters parameters;

    @Data
    public static class Parameters implements Serializable {

        private static final long serialVersionUID = 1L;

        private Integer angle;

        private String outputRatio;

        private Float xScale;

        private Float yScale;

        private Integer topOffset;

        private Integer bottomOffset;

        private Integer leftOffset;

        private Integer rightOffset;

        private Boolean bestQuality;

        private Boolean limitImageSize;

        private Boolean addWatermark;
    }
}
