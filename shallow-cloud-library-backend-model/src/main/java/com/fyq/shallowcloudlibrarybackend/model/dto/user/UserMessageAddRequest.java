package com.fyq.shallowcloudlibrarybackend.model.dto.user;

import lombok.Data;

@Data
public class UserMessageAddRequest {

    /**
     * 接收者用户 id
     */
    private Long userId;

    /**
     * 消息内容
     */
    private String content;

    /**
     * 消息类型：like / favor / comment / system
     */
    private String messageType;

    /**
     * 发送者用户 id（系统消息可为空）
     */
    private Long senderId;

    /**
     * 关联图片 id
     */
    private Long pictureId;

    /**
     * 关联评论 id
     */
    private Long commentId;

    /**
     * 消息状态：0-未读，1-已读；为空时默认未读
     */
    private Integer messageState;
}
