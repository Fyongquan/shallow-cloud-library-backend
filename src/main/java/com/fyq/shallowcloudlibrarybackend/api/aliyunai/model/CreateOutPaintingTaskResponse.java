package com.fyq.shallowcloudlibrarybackend.api.aliyunai.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 创建扩图任务响应
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateOutPaintingTaskResponse implements Serializable {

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
