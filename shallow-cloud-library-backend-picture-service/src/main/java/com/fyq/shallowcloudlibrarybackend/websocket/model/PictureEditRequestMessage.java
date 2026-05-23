package com.fyq.shallowcloudlibrarybackend.websocket.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 图片协同编辑请求消息
 */
@Data
public class PictureEditRequestMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 消息类型
     */
    private String type;

    /**
     * 编辑动作
     */
    private String editAction;

    /**
     * Unsaved edited image data URL.
     */
    private String imageData;
}
