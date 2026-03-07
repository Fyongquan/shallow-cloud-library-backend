package com.fyq.shallowcloudlibrarybackend.api.aliyunai.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 文生图任务创建响应
 */
@Data
public class Text2ImageTaskResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    private Output output;

    private String code;

    private String message;

    private String requestId;

    @Data
    public static class Output implements Serializable {

        private static final long serialVersionUID = 1L;

        private String taskId;

        private String taskStatus;
    }
}
