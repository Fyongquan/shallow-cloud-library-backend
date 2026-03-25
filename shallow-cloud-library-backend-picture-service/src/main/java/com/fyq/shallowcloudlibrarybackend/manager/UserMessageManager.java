package com.fyq.shallowcloudlibrarybackend.manager;

import cn.hutool.core.util.StrUtil;
import com.fyq.shallowcloudlibrarybackend.model.entity.PictureComment;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.UserMessageAddRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.Picture;
import com.fyq.shallowcloudlibrarybackend.model.enums.MessageTypeEnum;
import com.fyq.shallowcloudlibrarybackend.model.enums.PictureReviewStatusEnum;
import lombok.extern.slf4j.Slf4j;
import org.fyq.shallowcloudlibrarybackendserviceclient.service.UserFeignClient;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class UserMessageManager {

    private final UserFeignClient userFeignClient;

    public UserMessageManager(UserFeignClient userFeignClient) {
        this.userFeignClient = userFeignClient;
    }

    public void sendLikeNotification(Picture picture, Long senderId) {
        if (picture == null) {
            return;
        }
        sendMessage(picture.getUserId(), senderId, picture.getId(), null,
                MessageTypeEnum.LIKE.getValue(),
                String.format("你的图片《%s》收到了新的点赞", safePictureName(picture)),
                false);
    }

    public void sendFavorNotification(Picture picture, Long senderId) {
        if (picture == null) {
            return;
        }
        sendMessage(picture.getUserId(), senderId, picture.getId(), null,
                MessageTypeEnum.FAVOR.getValue(),
                String.format("你的图片《%s》被收藏了", safePictureName(picture)),
                false);
    }

    public void sendCommentNotification(Picture picture, Long senderId, Long commentId, String commentContent) {
        if (picture == null) {
            return;
        }
        String preview = StrUtil.blankToDefault(commentContent, "")
                .replace('\n', ' ')
                .trim();
        if (preview.length() > 40) {
            preview = preview.substring(0, 40) + "...";
        }
        String content = StrUtil.isBlank(preview)
                ? String.format("你的图片《%s》收到了新评论", safePictureName(picture))
                : String.format("你的图片《%s》收到了新评论：%s", safePictureName(picture), preview);
        sendMessage(picture.getUserId(), senderId, picture.getId(), commentId,
                MessageTypeEnum.COMMENT.getValue(), content, false);
    }

    public void sendCommentThumbNotification(Picture picture, PictureComment pictureComment, Long senderId) {
        if (picture == null || pictureComment == null || pictureComment.getUserId() == null) {
            return;
        }
        String content = String.format("你的评论收到了新的点赞（图片《%s》）", safePictureName(picture));
        sendMessage(
                pictureComment.getUserId(),
                senderId,
                picture.getId(),
                pictureComment.getId(),
                MessageTypeEnum.LIKE.getValue(),
                content,
                false
        );
    }

    public void sendReplyCommentNotification(Picture picture, Long senderId, Long commentId,
                                             String commentContent, Long replyUserId) {
        if (picture == null || replyUserId == null || replyUserId <= 0) {
            return;
        }
        String preview = StrUtil.blankToDefault(commentContent, "")
                .replace('\n', ' ')
                .trim();
        if (preview.length() > 40) {
            preview = preview.substring(0, 40) + "...";
        }
        String content = StrUtil.isBlank(preview)
                ? String.format("你的评论收到了新回复（图片《%s》）", safePictureName(picture))
                : String.format("你的评论收到了新回复（图片《%s》）：%s", safePictureName(picture), preview);
        sendMessage(replyUserId, senderId, picture.getId(), commentId,
                MessageTypeEnum.COMMENT.getValue(), content, false);
    }

    public void sendReviewNotification(Picture picture, Integer reviewStatus, String reviewMessage, Long reviewerId) {
        if (picture == null || picture.getUserId() == null) {
            return;
        }
        String content;
        if (PictureReviewStatusEnum.PASS.getValue().equals(reviewStatus)) {
            content = String.format("你提交到公共图库的图片《%s》已通过审核", safePictureName(picture));
        } else if (PictureReviewStatusEnum.REJECT.getValue().equals(reviewStatus)) {
            content = String.format("你提交到公共图库的图片《%s》未通过审核", safePictureName(picture));
            if (StrUtil.isNotBlank(reviewMessage)) {
                content += "，原因：" + reviewMessage;
            }
        } else {
            content = String.format("你的图片《%s》审核状态已更新", safePictureName(picture));
        }
        sendMessage(picture.getUserId(), reviewerId, picture.getId(), null,
                MessageTypeEnum.SYSTEM.getValue(), content, true);
    }

    private void sendMessage(Long userId, Long senderId, Long pictureId, Long commentId,
                             String messageType, String content, boolean allowSelf) {
        if (userId == null || userId <= 0 || StrUtil.isBlank(content)) {
            return;
        }
        if (!allowSelf && senderId != null && userId.equals(senderId)) {
            return;
        }

        UserMessageAddRequest addRequest = new UserMessageAddRequest();
        addRequest.setUserId(userId);
        addRequest.setSenderId(senderId);
        addRequest.setPictureId(pictureId);
        addRequest.setCommentId(commentId);
        addRequest.setMessageType(messageType);
        addRequest.setContent(content);

        try {
            Boolean result = userFeignClient.addMessage(addRequest);
            if (!Boolean.TRUE.equals(result)) {
                log.warn("send message failed, userId={}, messageType={}, pictureId={}", userId, messageType, pictureId);
            }
        } catch (Exception e) {
            // 通知失败不影响主流程
            log.warn("send message exception, userId={}, messageType={}, pictureId={}", userId, messageType, pictureId, e);
        }
    }

    private String safePictureName(Picture picture) {
        if (StrUtil.isNotBlank(picture.getName())) {
            return picture.getName();
        }
        return "未命名图片";
    }
}
