package com.fyq.shallowcloudlibrarybackend.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.exception.ThrowUtils;
import com.fyq.shallowcloudlibrarybackend.manager.UserMessageManager;
import com.fyq.shallowcloudlibrarybackend.mapper.PictureFavorMapper;
import com.fyq.shallowcloudlibrarybackend.model.entity.Picture;
import com.fyq.shallowcloudlibrarybackend.model.entity.PictureFavor;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.service.PictureFavorService;
import com.fyq.shallowcloudlibrarybackend.service.PictureService;
import org.springframework.stereotype.Service;

@Service
public class PictureFavorServiceImpl extends ServiceImpl<PictureFavorMapper, PictureFavor> implements PictureFavorService {

    private final PictureService pictureService;

    private final UserMessageManager userMessageManager;

    public PictureFavorServiceImpl(PictureService pictureService, UserMessageManager userMessageManager) {
        this.pictureService = pictureService;
        this.userMessageManager = userMessageManager;
    }

    @Override
    public boolean doFavor(Long pictureId, User loginUser) {
        Picture picture = validatePictureAndUser(pictureId, loginUser);
        boolean exists = this.lambdaQuery()
                .eq(PictureFavor::getPictureId, pictureId)
                .eq(PictureFavor::getUserId, loginUser.getId())
                .exists();
        if (exists) {
            return true;
        }
        PictureFavor pictureFavor = new PictureFavor();
        pictureFavor.setPictureId(pictureId);
        pictureFavor.setUserId(loginUser.getId());
        boolean result = this.save(pictureFavor);
        if (result) {
            userMessageManager.sendFavorNotification(picture, loginUser.getId());
        }
        return result;
    }

    @Override
    public boolean undoFavor(Long pictureId, User loginUser) {
        validatePictureAndUser(pictureId, loginUser);
        return this.lambdaUpdate()
                .eq(PictureFavor::getPictureId, pictureId)
                .eq(PictureFavor::getUserId, loginUser.getId())
                .remove();
    }

    @Override
    public boolean hasFavor(Long pictureId, Long userId) {
        if (pictureId == null || pictureId <= 0 || userId == null || userId <= 0) {
            return false;
        }
        return this.lambdaQuery()
                .eq(PictureFavor::getPictureId, pictureId)
                .eq(PictureFavor::getUserId, userId)
                .exists();
    }

    @Override
    public long countByPictureId(Long pictureId) {
        if (pictureId == null || pictureId <= 0) {
            return 0L;
        }
        return this.lambdaQuery()
                .eq(PictureFavor::getPictureId, pictureId)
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
