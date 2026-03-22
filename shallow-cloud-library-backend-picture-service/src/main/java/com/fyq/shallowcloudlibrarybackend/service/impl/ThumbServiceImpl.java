package com.fyq.shallowcloudlibrarybackend.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.constant.ScoreConstant;
import com.fyq.shallowcloudlibrarybackend.exception.ThrowUtils;
import com.fyq.shallowcloudlibrarybackend.manager.UserMessageManager;
import com.fyq.shallowcloudlibrarybackend.mapper.ThumbMapper;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.UserScoreChangeRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.Picture;
import com.fyq.shallowcloudlibrarybackend.model.entity.Thumb;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.service.PictureService;
import com.fyq.shallowcloudlibrarybackend.service.ThumbService;
import org.fyq.shallowcloudlibrarybackendserviceclient.service.UserFeignClient;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

@Service
public class ThumbServiceImpl extends ServiceImpl<ThumbMapper, Thumb> implements ThumbService {

    private final PictureService pictureService;
    private final UserMessageManager userMessageManager;
    private final UserFeignClient userFeignClient;

    public ThumbServiceImpl(PictureService pictureService,
                            UserMessageManager userMessageManager,
                            UserFeignClient userFeignClient) {
        this.pictureService = pictureService;
        this.userMessageManager = userMessageManager;
        this.userFeignClient = userFeignClient;
    }

    @Override
    public boolean doThumb(Long pictureId, User loginUser) {
        Picture picture = validatePictureAndUser(pictureId, loginUser);
        Long userId = loginUser.getId();

        Thumb historyThumb = this.baseMapper.selectAnyByUserIdAndPictureId(userId, pictureId);
        if (historyThumb != null) {
            if (Integer.valueOf(0).equals(historyThumb.getIsDelete())) {
                return true;
            }
            boolean recovered = this.baseMapper.recoverById(historyThumb.getId()) > 0;
            if (recovered) {
                userMessageManager.sendLikeNotification(picture, userId);
                rewardPictureOwnerByThumb(picture, loginUser);
            }
            return recovered;
        }

        Thumb thumb = new Thumb();
        thumb.setPictureId(pictureId);
        thumb.setUserId(userId);
        try {
            boolean result = this.save(thumb);
            if (result) {
                userMessageManager.sendLikeNotification(picture, userId);
                rewardPictureOwnerByThumb(picture, loginUser);
            }
            return result;
        } catch (DuplicateKeyException e) {
            // 并发兜底：若冲突来自历史逻辑删除记录，恢复即可；若已存在有效点赞，则视为幂等成功
            Thumb existed = this.baseMapper.selectAnyByUserIdAndPictureId(userId, pictureId);
            if (existed == null) {
                return false;
            }
            if (Integer.valueOf(0).equals(existed.getIsDelete())) {
                return true;
            }
            boolean recovered = this.baseMapper.recoverById(existed.getId()) > 0;
            if (recovered) {
                userMessageManager.sendLikeNotification(picture, userId);
                rewardPictureOwnerByThumb(picture, loginUser);
            }
            return recovered;
        }
    }

    @Override
    public boolean undoThumb(Long pictureId, User loginUser) {
        Picture picture = validatePictureAndUser(pictureId, loginUser);
        boolean removed = this.lambdaUpdate()
                .eq(Thumb::getPictureId, pictureId)
                .eq(Thumb::getUserId, loginUser.getId())
                .remove();
        if (removed) {
            revokePictureOwnerThumbReward(picture, loginUser);
        }
        return removed;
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

    private void rewardPictureOwnerByThumb(Picture picture, User loginUser) {
        if (picture == null || picture.getUserId() == null || loginUser == null || loginUser.getId() == null) {
            return;
        }
        if (picture.getUserId().equals(loginUser.getId())) {
            return;
        }
        UserScoreChangeRequest scoreChangeRequest = new UserScoreChangeRequest();
        scoreChangeRequest.setUserId(picture.getUserId());
        scoreChangeRequest.setScoreChange(ScoreConstant.THUMB_REWARD_SCORE);
        scoreChangeRequest.setBizType(ScoreConstant.BIZ_TYPE_THUMB_REWARD);
        scoreChangeRequest.setBizKey(picture.getId() + ":" + loginUser.getId());
        scoreChangeRequest.setDescription("图片被点赞奖励");
        scoreChangeRequest.setDailyLimit(ScoreConstant.DAILY_REWARD_LIMIT);
        scoreChangeRequest.setRejectDuplicateBizKey(true);
        userFeignClient.changeScore(scoreChangeRequest);
    }

    private void revokePictureOwnerThumbReward(Picture picture, User loginUser) {
        if (picture == null || picture.getUserId() == null || loginUser == null || loginUser.getId() == null) {
            return;
        }
        if (picture.getUserId().equals(loginUser.getId())) {
            return;
        }
        UserScoreChangeRequest scoreChangeRequest = new UserScoreChangeRequest();
        scoreChangeRequest.setUserId(picture.getUserId());
        scoreChangeRequest.setScoreChange(-ScoreConstant.THUMB_REWARD_SCORE);
        scoreChangeRequest.setBizType(ScoreConstant.BIZ_TYPE_THUMB_REVOKE);
        scoreChangeRequest.setRelatedBizType(ScoreConstant.BIZ_TYPE_THUMB_REWARD);
        scoreChangeRequest.setBizKey(picture.getId() + ":" + loginUser.getId());
        scoreChangeRequest.setDescription("取消点赞回收积分");
        scoreChangeRequest.setRejectDuplicateBizKey(true);
        userFeignClient.changeScore(scoreChangeRequest);
    }
}
