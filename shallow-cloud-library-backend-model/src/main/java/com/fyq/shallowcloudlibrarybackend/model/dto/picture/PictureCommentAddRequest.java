package com.fyq.shallowcloudlibrarybackend.model.dto.picture;

import lombok.Data;

import java.io.Serializable;

@Data
public class PictureCommentAddRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long pictureId;

    /**
     * 父评论 id，传空或 0 表示一级评论
     */
    private Long parentId;

    /**
     * 被回复用户 id（可选）
     */
    private Long replyUserId;

    private String content;
}
