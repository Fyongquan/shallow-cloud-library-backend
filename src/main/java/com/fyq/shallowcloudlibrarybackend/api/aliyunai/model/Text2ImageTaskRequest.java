package com.fyq.shallowcloudlibrarybackend.api.aliyunai.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 文生图任务请求
 */
@Data
public class Text2ImageTaskRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private String model = "wanx-v1";

    private Input input;

    private Parameters parameters;

    @Data
    public static class Input implements Serializable {

        private static final long serialVersionUID = 1L;

        private String prompt;
    }

    @Data
    public static class Parameters implements Serializable {

        private static final long serialVersionUID = 1L;

        private String style = "<auto>";

        private String size = "1024*1024";

        private Integer n = 1;
    }
}
