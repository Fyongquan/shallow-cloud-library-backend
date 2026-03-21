package com.fyq.shallowcloudlibrarybackend.service.impl;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.constant.ScoreConstant;
import com.fyq.shallowcloudlibrarybackend.constant.UserConstant;
import com.fyq.shallowcloudlibrarybackend.exception.BusinessException;
import com.fyq.shallowcloudlibrarybackend.exception.ThrowUtils;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.UserScoreChangeRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.UserScoreRecordQueryRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.VipScoreExchangeRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.entity.UserScoreRecord;
import com.fyq.shallowcloudlibrarybackend.model.enums.VipPackageTypeEnum;
import com.fyq.shallowcloudlibrarybackend.model.vo.UserScoreInfoVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.UserScoreRecordVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.VipPackageVO;
import com.fyq.shallowcloudlibrarybackend.service.UserScoreRecordService;
import com.fyq.shallowcloudlibrarybackend.service.UserScoreService;
import com.fyq.shallowcloudlibrarybackend.service.UserService;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Arrays;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import java.util.stream.Collectors;

/**
 * 积分与会员商城服务实现
 */
@Service
public class UserScoreServiceImpl implements UserScoreService {

    private final UserService userService;
    private final UserScoreRecordService userScoreRecordService;

    private final ConcurrentHashMap<Long, ReentrantLock> userScoreLockMap = new ConcurrentHashMap<>();

    public UserScoreServiceImpl(UserService userService, UserScoreRecordService userScoreRecordService) {
        this.userService = userService;
        this.userScoreRecordService = userScoreRecordService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean changeUserScore(UserScoreChangeRequest request) {
        validateScoreChangeRequest(request);
        Long userId = request.getUserId();
        ReentrantLock lock = userScoreLockMap.computeIfAbsent(userId, key -> new ReentrantLock());
        lock.lock();
        try {
            User latestUser = userService.getById(userId);
            ThrowUtils.throwIf(latestUser == null, ErrorCode.NOT_FOUND_ERROR, "用户不存在");
            String bizType = request.getBizType().trim();
            String bizKey = StrUtil.trimToNull(request.getBizKey());
            int scoreChange = request.getScoreChange();

            if (Boolean.TRUE.equals(request.getRejectDuplicateBizKey()) && StrUtil.isNotBlank(bizKey)) {
                boolean duplicated = userScoreRecordService.lambdaQuery()
                        .eq(UserScoreRecord::getUserId, userId)
                        .eq(UserScoreRecord::getBizType, bizType)
                        .eq(UserScoreRecord::getBizKey, bizKey)
                        .exists();
                if (duplicated) {
                    return false;
                }
            }

            String relatedBizType = StrUtil.trimToNull(request.getRelatedBizType());
            if (StrUtil.isNotBlank(relatedBizType) && StrUtil.isNotBlank(bizKey)) {
                boolean relatedExists = userScoreRecordService.lambdaQuery()
                        .eq(UserScoreRecord::getUserId, userId)
                        .eq(UserScoreRecord::getBizType, relatedBizType)
                        .eq(UserScoreRecord::getBizKey, bizKey)
                        .gt(UserScoreRecord::getScoreChange, 0)
                        .exists();
                if (!relatedExists) {
                    return false;
                }
            }

            if (scoreChange > 0 && request.getDailyLimit() != null && request.getDailyLimit() > 0) {
                Date beginOfDay = DateUtil.beginOfDay(new Date());
                long dailyCount = userScoreRecordService.lambdaQuery()
                        .eq(UserScoreRecord::getUserId, userId)
                        .eq(UserScoreRecord::getBizType, bizType)
                        .gt(UserScoreRecord::getScoreChange, 0)
                        .ge(UserScoreRecord::getCreateTime, beginOfDay)
                        .count();
                if (dailyCount >= request.getDailyLimit()) {
                    return false;
                }
            }

            long scoreBefore = ObjUtil.defaultIfNull(latestUser.getUserScore(), 0L);
            long scoreAfter = scoreBefore + scoreChange;
            if (Boolean.TRUE.equals(request.getCheckScoreEnough()) && scoreChange < 0 && scoreAfter < 0) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "积分不足");
            }

            User updateUser = new User();
            updateUser.setId(userId);
            updateUser.setUserScore(scoreAfter);
            boolean updated = userService.updateById(updateUser);
            ThrowUtils.throwIf(!updated, ErrorCode.OPERATION_ERROR, "更新用户积分失败");

            UserScoreRecord record = new UserScoreRecord();
            record.setUserId(userId);
            record.setScoreChange(scoreChange);
            record.setScoreBefore(scoreBefore);
            record.setScoreAfter(scoreAfter);
            record.setBizType(bizType);
            record.setBizKey(bizKey);
            record.setDescription(StrUtil.emptyToDefault(request.getDescription(), "积分变更"));
            boolean saved = userScoreRecordService.save(record);
            ThrowUtils.throwIf(!saved, ErrorCode.OPERATION_ERROR, "保存积分流水失败");
            return true;
        } finally {
            lock.unlock();
        }
    }

    @Override
    public UserScoreInfoVO getMyScoreInfo(User loginUser) {
        ThrowUtils.throwIf(loginUser == null || loginUser.getId() == null, ErrorCode.NOT_LOGIN_ERROR);
        User latestUser = userService.getById(loginUser.getId());
        ThrowUtils.throwIf(latestUser == null, ErrorCode.NOT_FOUND_ERROR, "用户不存在");
        refreshVipStatusIfExpired(latestUser);
        UserScoreInfoVO userScoreInfoVO = new UserScoreInfoVO();
        userScoreInfoVO.setUserId(latestUser.getId());
        userScoreInfoVO.setUserRole(latestUser.getUserRole());
        userScoreInfoVO.setVipExpireTime(latestUser.getVipExpireTime());
        userScoreInfoVO.setUserScore(ObjUtil.defaultIfNull(latestUser.getUserScore(), 0L));
        return userScoreInfoVO;
    }

    @Override
    public Page<UserScoreRecordVO> listMyScoreRecord(User loginUser, UserScoreRecordQueryRequest request) {
        ThrowUtils.throwIf(loginUser == null || loginUser.getId() == null, ErrorCode.NOT_LOGIN_ERROR);
        ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR);
        long current = request.getCurrent();
        long pageSize = request.getPageSize();
        ThrowUtils.throwIf(current <= 0 || pageSize <= 0 || pageSize > 50, ErrorCode.PARAMS_ERROR);
        Page<UserScoreRecord> page = userScoreRecordService.lambdaQuery()
                .eq(UserScoreRecord::getUserId, loginUser.getId())
                .eq(StrUtil.isNotBlank(request.getBizType()), UserScoreRecord::getBizType, request.getBizType())
                .orderByDesc(UserScoreRecord::getCreateTime)
                .orderByDesc(UserScoreRecord::getId)
                .page(new Page<>(current, pageSize));
        Page<UserScoreRecordVO> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        List<UserScoreRecordVO> recordVOList = page.getRecords().stream().map(record -> {
            UserScoreRecordVO vo = new UserScoreRecordVO();
            BeanUtils.copyProperties(record, vo);
            vo.setCreateTime(record.getCreateTime() == null ? null : DateUtil.formatDateTime(record.getCreateTime()));
            return vo;
        }).collect(Collectors.toList());
        voPage.setRecords(recordVOList);
        return voPage;
    }

    @Override
    public List<VipPackageVO> listVipPackages() {
        return Arrays.stream(VipPackageTypeEnum.values()).map(vipPackageTypeEnum -> {
            VipPackageVO vipPackageVO = new VipPackageVO();
            vipPackageVO.setPackageType(vipPackageTypeEnum.getValue());
            vipPackageVO.setPackageName(vipPackageTypeEnum.getText());
            vipPackageVO.setMonthCount(vipPackageTypeEnum.getMonthCount());
            vipPackageVO.setScoreCost(vipPackageTypeEnum.getScoreCost());
            vipPackageVO.setDescription(vipPackageTypeEnum.getDescription());
            return vipPackageVO;
        }).collect(Collectors.toList());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean exchangeVipByScore(User loginUser, VipScoreExchangeRequest request) {
        ThrowUtils.throwIf(loginUser == null || loginUser.getId() == null, ErrorCode.NOT_LOGIN_ERROR);
        ThrowUtils.throwIf(request == null || StrUtil.isBlank(request.getPackageType()), ErrorCode.PARAMS_ERROR);
        VipPackageTypeEnum packageTypeEnum = VipPackageTypeEnum.getByValue(request.getPackageType());
        ThrowUtils.throwIf(packageTypeEnum == null, ErrorCode.PARAMS_ERROR, "会员套餐类型不合法");

        UserScoreChangeRequest scoreChangeRequest = new UserScoreChangeRequest();
        scoreChangeRequest.setUserId(loginUser.getId());
        scoreChangeRequest.setScoreChange(-packageTypeEnum.getScoreCost());
        scoreChangeRequest.setBizType(ScoreConstant.BIZ_TYPE_VIP_EXCHANGE_COST);
        scoreChangeRequest.setBizKey(packageTypeEnum.getValue() + ":" + System.currentTimeMillis());
        scoreChangeRequest.setDescription("积分兑换" + packageTypeEnum.getText());
        scoreChangeRequest.setCheckScoreEnough(true);
        boolean changed = changeUserScore(scoreChangeRequest);
        ThrowUtils.throwIf(!changed, ErrorCode.OPERATION_ERROR, "积分扣减失败");

        appendVipDuration(loginUser.getId(), packageTypeEnum.getMonthCount());
        return true;
    }

    @Override
    public boolean isVipActive(User user) {
        if (user == null || user.getId() == null) {
            return false;
        }
        if (UserConstant.ADMIN_ROLE.equals(user.getUserRole())) {
            return true;
        }
        if (!UserConstant.VIP_ROLE.equals(user.getUserRole())) {
            return false;
        }
        Date vipExpireTime = user.getVipExpireTime();
        if (vipExpireTime == null) {
            return false;
        }
        if (vipExpireTime.after(new Date())) {
            return true;
        }
        refreshVipStatusIfExpired(user);
        return false;
    }

    private void appendVipDuration(Long userId, int monthCount) {
        User latestUser = userService.getById(userId);
        ThrowUtils.throwIf(latestUser == null, ErrorCode.NOT_FOUND_ERROR, "用户不存在");
        Calendar calendar = Calendar.getInstance();
        Date now = new Date();
        Date baseExpireTime = latestUser.getVipExpireTime();
        if (baseExpireTime != null && baseExpireTime.after(now)) {
            calendar.setTime(baseExpireTime);
        } else {
            calendar.setTime(now);
        }
        calendar.add(Calendar.MONTH, monthCount);

        User updateUser = new User();
        updateUser.setId(latestUser.getId());
        updateUser.setUserRole(UserConstant.VIP_ROLE);
        updateUser.setVipExpireTime(calendar.getTime());
        if (latestUser.getVipNumber() == null) {
            long vipCount = userService.lambdaQuery().isNotNull(User::getVipNumber).count();
            updateUser.setVipNumber(10000L + vipCount + 1);
        }
        boolean updated = userService.updateById(updateUser);
        ThrowUtils.throwIf(!updated, ErrorCode.OPERATION_ERROR, "会员兑换失败");
    }

    private void refreshVipStatusIfExpired(User user) {
        if (user == null || user.getId() == null) {
            return;
        }
        if (!UserConstant.VIP_ROLE.equals(user.getUserRole())) {
            return;
        }
        Date vipExpireTime = user.getVipExpireTime();
        if (vipExpireTime != null && vipExpireTime.after(new Date())) {
            return;
        }
        User updateUser = new User();
        updateUser.setId(user.getId());
        updateUser.setUserRole(UserConstant.DEFAULT_ROLE);
        boolean updated = userService.updateById(updateUser);
        if (updated) {
            user.setUserRole(UserConstant.DEFAULT_ROLE);
        }
    }

    private void validateScoreChangeRequest(UserScoreChangeRequest request) {
        ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(request.getUserId() == null || request.getUserId() <= 0, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(request.getScoreChange() == null || request.getScoreChange() == 0, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(StrUtil.isBlank(request.getBizType()), ErrorCode.PARAMS_ERROR);
    }
}
