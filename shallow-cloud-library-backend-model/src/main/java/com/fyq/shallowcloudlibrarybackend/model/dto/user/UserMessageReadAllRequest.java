package com.fyq.shallowcloudlibrarybackend.model.dto.user;

import lombok.Data;

import java.util.List;

@Data
public class UserMessageReadAllRequest {

    /**
     * 单个消息类型
     */
    private String messageType;

    /**
     * 多个消息类型
     */
    private List<String> messageTypeList;
}
