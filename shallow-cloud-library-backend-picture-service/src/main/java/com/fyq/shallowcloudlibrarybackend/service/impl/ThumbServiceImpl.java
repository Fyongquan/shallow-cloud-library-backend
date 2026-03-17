package com.fyq.shallowcloudlibrarybackend.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.exception.ThrowUtils;
import com.fyq.shallowcloudlibrarybackend.manager.UserMessageManager;
import com.fyq.shallowcloudlibrarybackend.mapper.ThumbMapper;
import com.fyq.shallowcloudlibrarybackend.model.entity.Picture;
import com.fyq.shallowcloudlibrarybackend.model.entity.Thumb;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.service.PictureService;
import com.fyq.shallowcloudlibrarybackend.service.ThumbService;
import org.springframework.stereotype.Service;

@Service
public class ThumbServiceImpl extends ServiceImpl<ThumbMapper, Thumb> implements ThumbService {

    private final PictureService pictureService;

    private final UserMessageManager userMessageManager;

    public ThumbServiceImpl(PictureService pictureService, UserMessageManager userMessageManager) {
        this.pictureService = pictureService;
        this.userMessageManager = userMessageManager;
    }

    @Override
    public boolean doThumb(Long pictureId, User loginUser) {
        Picture picture = validatePictureAndUser(pictureId, loginUser);
        boolean exists = this.lambdaQuery()
                .eq(Thumb::getPictureId, pictureId)
                .eq(Thumb::getUserId, loginUser.getId())
                .exists();
        if (exists) {
            return true;
        }
        Thumb thumb = new Thumb();
        thumb.setPictureId(pictureId);
        thumb.setUserId(loginUser.getId());
        boolean result = this.save(thumb);
        if (result) {
            userMessageManager.sendLikeNotification(picture, loginUser.getId());
        }
        return result;
    }

    @Override
    public boolean undoThumb(Long pictureId, User loginUser) {
        validatePictureAndUser(pictureId, loginUser);
        return this.lambdaUpdate()
                .eq(Thumb::getPictureId, pictureId)
                .eq(Thumb::getUserId, loginUser.getId())
                .remove();
    }

    @Override
    public boolean hasThumb(Long pictureId, Long userId) {
        if (pictureId == null || pictureId <= 0 || userId == null || userId <= 0) {
            return false;
        }
        return this.lambdaQuery()
                .eq(Thumb::getPictureId, pictureId)
                .eq(Thumb::getUserId, userId)
                .exists();
    }

    @Override
    public long countByPictureId(Long pictureId) {
        if (pictureId == null || pictureId <= 0) {
            return 0L;
        }
        return this.lambdaQuery()
                .eq(Thumb::getPictureId, pictureId)
                .count();
    }

    private Picture validatePictureAndUser(Long pictureId, User loginUser) {
        ThrowUtils.throwIf(pictureId == null || pictureId <= 0, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(loginUser == null || loginUser.getId() == null, ErrorCode.NOT_LOGIN_ERROR);
        Picture picture = pictureService.getById(pictureId);
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");
        return picture;
    }
}
