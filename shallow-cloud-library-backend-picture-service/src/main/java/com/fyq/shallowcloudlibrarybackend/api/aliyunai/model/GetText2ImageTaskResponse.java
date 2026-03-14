package com.fyq.shallowcloudlibrarybackend.api.aliyunai.model;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 文生图任务查询响应
 */
@Data
public class GetText2ImageTaskResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    private String requestId;

    private Output output;

    @Data
    public static class Output implements Serializable {

        private static final long serialVersionUID = 1L;

        private String taskId;

        private String taskStatus;

        private TaskMetrics taskMetrics;

        private List<Text2ImageResult> results;
    }

    @Data
    public static class TaskMetrics implements Serializable {

        private static final long serialVersionUID = 1L;

        private Integer total;

        private Integer succeeded;

        private Integer failed;
    }

    @Data
    public static class Text2ImageResult implements Serializable {

        private static final long serialVersionUID = 1L;

        private String url;
    }
}
