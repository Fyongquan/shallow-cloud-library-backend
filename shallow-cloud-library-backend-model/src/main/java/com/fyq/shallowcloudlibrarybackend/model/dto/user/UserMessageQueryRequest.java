package com.fyq.shallowcloudlibrarybackend.model.dto.user;

import com.fyq.shallowcloudlibrarybackend.common.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class UserMessageQueryRequest extends PageRequest {

    /**
     * 单个消息类型
     */
    private String messageType;

    /**
     * 多个消息类型（用于互动消息聚合查询）
     */
    private List<String> messageTypeList;

    /**
     * 消息状态：0-未读，1-已读
     */
    private Integer messageState;
}
