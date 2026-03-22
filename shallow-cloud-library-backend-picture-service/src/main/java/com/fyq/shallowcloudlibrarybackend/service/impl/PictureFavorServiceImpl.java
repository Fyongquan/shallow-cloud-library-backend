package com.fyq.shallowcloudlibrarybackend.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.constant.ScoreConstant;
import com.fyq.shallowcloudlibrarybackend.exception.ThrowUtils;
import com.fyq.shallowcloudlibrarybackend.manager.UserMessageManager;
import com.fyq.shallowcloudlibrarybackend.mapper.PictureFavorMapper;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.UserScoreChangeRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.Picture;
import com.fyq.shallowcloudlibrarybackend.model.entity.PictureFavor;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.service.PictureFavorService;
import com.fyq.shallowcloudlibrarybackend.service.PictureService;
import org.fyq.shallowcloudlibrarybackendserviceclient.service.UserFeignClient;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

@Service
public class PictureFavorServiceImpl extends ServiceImpl<PictureFavorMapper, PictureFavor>
        implements PictureFavorService {

    private final PictureService pictureService;
    private final UserMessageManager userMessageManager;
    private final UserFeignClient userFeignClient;

    public PictureFavorServiceImpl(PictureService pictureService,
                                   UserMessageManager userMessageManager,
                                   UserFeignClient userFeignClient) {
        this.pictureService = pictureService;
        this.userMessageManager = userMessageManager;
        this.userFeignClient = userFeignClient;
    }

    @Override
    public boolean doFavor(Long pictureId, User loginUser) {
        Picture picture = validatePictureAndUser(pictureId, loginUser);
        Long userId = loginUser.getId();

        PictureFavor historyFavor = this.baseMapper.selectAnyByUserIdAndPictureId(userId, pictureId);
        if (historyFavor != null) {
            if (Integer.valueOf(0).equals(historyFavor.getIsDelete())) {
                return true;
            }
            boolean recovered = this.baseMapper.recoverById(historyFavor.getId()) > 0;
            if (recovered) {
                userMessageManager.sendFavorNotification(picture, userId);
                rewardPictureOwnerByFavor(picture, loginUser);
            }
            return recovered;
        }

        PictureFavor pictureFavor = new PictureFavor();
        pictureFavor.setPictureId(pictureId);
        pictureFavor.setUserId(userId);
        try {
            boolean result = this.save(pictureFavor);
            if (result) {
                userMessageManager.sendFavorNotification(picture, userId);
                rewardPictureOwnerByFavor(picture, loginUser);
            }
            return result;
        } catch (DuplicateKeyException e) {
            // 并发兜底：优先恢复历史记录，已存在有效收藏则视为幂等成功
            PictureFavor existed = this.baseMapper.selectAnyByUserIdAndPictureId(userId, pictureId);
            if (existed == null) {
                return false;
            }
            if (Integer.valueOf(0).equals(existed.getIsDelete())) {
                return true;
            }
            boolean recovered = this.baseMapper.recoverById(existed.getId()) > 0;
            if (recovered) {
                userMessageManager.sendFavorNotification(picture, userId);
                rewardPictureOwnerByFavor(picture, loginUser);
            }
            return recovered;
        }
    }

    @Override
    public boolean undoFavor(Long pictureId, User loginUser) {
        Picture picture = validatePictureAndUser(pictureId, loginUser);
        boolean removed = this.lambdaUpdate()
                .eq(PictureFavor::getPictureId, pictureId)
                .eq(PictureFavor::getUserId, loginUser.getId())
                .remove();
        if (removed) {
            revokePictureOwnerFavorReward(picture, loginUser);
        }
        return removed;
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

    private void rewardPictureOwnerByFavor(Picture picture, User loginUser) {
        if (picture == null || picture.getUserId() == null || loginUser == null || loginUser.getId() == null) {
            return;
        }
        if (picture.getUserId().equals(loginUser.getId())) {
            return;
        }
        UserScoreChangeRequest scoreChangeRequest = new UserScoreChangeRequest();
        scoreChangeRequest.setUserId(picture.getUserId());
        scoreChangeRequest.setScoreChange(ScoreConstant.FAVOR_REWARD_SCORE);
        scoreChangeRequest.setBizType(ScoreConstant.BIZ_TYPE_FAVOR_REWARD);
        scoreChangeRequest.setBizKey(picture.getId() + ":" + loginUser.getId());
        scoreChangeRequest.setDescription("图片被收藏奖励");
        scoreChangeRequest.setDailyLimit(ScoreConstant.DAILY_REWARD_LIMIT);
        scoreChangeRequest.setRejectDuplicateBizKey(true);
        userFeignClient.changeScore(scoreChangeRequest);
    }

    private void revokePictureOwnerFavorReward(Picture picture, User loginUser) {
        if (picture == null || picture.getUserId() == null || loginUser == null || loginUser.getId() == null) {
            return;
        }
        if (picture.getUserId().equals(loginUser.getId())) {
            return;
        }
        UserScoreChangeRequest scoreChangeRequest = new UserScoreChangeRequest();
        scoreChangeRequest.setUserId(picture.getUserId());
        scoreChangeRequest.setScoreChange(-ScoreConstant.FAVOR_REWARD_SCORE);
        scoreChangeRequest.setBizType(ScoreConstant.BIZ_TYPE_FAVOR_REVOKE);
        scoreChangeRequest.setRelatedBizType(ScoreConstant.BIZ_TYPE_FAVOR_REWARD);
        scoreChangeRequest.setBizKey(picture.getId() + ":" + loginUser.getId());
        scoreChangeRequest.setDescription("取消收藏回收积分");
        scoreChangeRequest.setRejectDuplicateBizKey(true);
        userFeignClient.changeScore(scoreChangeRequest);
    }
}
