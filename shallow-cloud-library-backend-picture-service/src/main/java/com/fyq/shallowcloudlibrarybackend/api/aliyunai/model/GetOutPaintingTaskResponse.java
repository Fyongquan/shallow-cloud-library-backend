package com.fyq.shallowcloudlibrarybackend.api.aliyunai.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * 查询扩图任务响应
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class GetOutPaintingTaskResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    private String requestId;

    private Output output;

    @Data
    public static class Output implements Serializable {

        private static final long serialVersionUID = 1L;

        private String taskId;

        private String taskStatus;

        private String submitTime;

        private String scheduledTime;

        private String endTime;

        private String outputImageUrl;

        private String code;

        private String message;

        private TaskMetrics taskMetrics;
    }

    @Data
    public static class TaskMetrics implements Serializable {

        private static final long serialVersionUID = 1L;

        private Integer total;

        private Integer succeeded;

        private Integer failed;
    }
}
