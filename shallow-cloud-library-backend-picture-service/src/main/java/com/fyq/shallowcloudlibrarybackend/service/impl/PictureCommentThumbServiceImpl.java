package com.fyq.shallowcloudlibrarybackend.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.exception.ThrowUtils;
import com.fyq.shallowcloudlibrarybackend.mapper.PictureCommentMapper;
import com.fyq.shallowcloudlibrarybackend.mapper.PictureCommentThumbMapper;
import com.fyq.shallowcloudlibrarybackend.model.entity.PictureComment;
import com.fyq.shallowcloudlibrarybackend.model.entity.PictureCommentThumb;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.service.PictureCommentThumbService;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class PictureCommentThumbServiceImpl extends ServiceImpl<PictureCommentThumbMapper, PictureCommentThumb>
        implements PictureCommentThumbService {

    private final PictureCommentMapper pictureCommentMapper;

    public PictureCommentThumbServiceImpl(PictureCommentMapper pictureCommentMapper) {
        this.pictureCommentMapper = pictureCommentMapper;
    }

    @Override
    public boolean doThumb(Long commentId, User loginUser) {
        validateCommentAndUser(commentId, loginUser);
        Long userId = loginUser.getId();

        PictureCommentThumb historyThumb = this.baseMapper.selectAnyByUserIdAndCommentId(userId, commentId);
        if (historyThumb != null) {
            if (Integer.valueOf(0).equals(historyThumb.getIsDelete())) {
                return true;
            }
            return this.baseMapper.recoverById(historyThumb.getId()) > 0;
        }

        PictureCommentThumb commentThumb = new PictureCommentThumb();
        commentThumb.setCommentId(commentId);
        commentThumb.setUserId(userId);
        try {
            return this.save(commentThumb);
        } catch (DuplicateKeyException e) {
            PictureCommentThumb existed = this.baseMapper.selectAnyByUserIdAndCommentId(userId, commentId);
            if (existed == null) {
                return false;
            }
            if (Integer.valueOf(0).equals(existed.getIsDelete())) {
                return true;
            }
            return this.baseMapper.recoverById(existed.getId()) > 0;
        }
    }

    @Override
    public boolean undoThumb(Long commentId, User loginUser) {
        validateCommentAndUser(commentId, loginUser);
        return this.lambdaUpdate()
                .eq(PictureCommentThumb::getCommentId, commentId)
                .eq(PictureCommentThumb::getUserId, loginUser.getId())
                .remove();
    }

    @Override
    public boolean hasThumb(Long commentId, Long userId) {
        if (commentId == null || commentId <= 0 || userId == null || userId <= 0) {
            return false;
        }
        return this.lambdaQuery()
                .eq(PictureCommentThumb::getCommentId, commentId)
                .eq(PictureCommentThumb::getUserId, userId)
                .exists();
    }

    @Override
    public long countByCommentId(Long commentId) {
        if (commentId == null || commentId <= 0) {
            return 0L;
        }
        return this.lambdaQuery()
                .eq(PictureCommentThumb::getCommentId, commentId)
                .count();
    }

    @Override
    public Map<Long, Long> countByCommentIds(List<Long> commentIds) {
        if (CollUtil.isEmpty(commentIds)) {
            return Collections.emptyMap();
        }
        QueryWrapper<PictureCommentThumb> queryWrapper = new QueryWrapper<>();
        queryWrapper.select("commentId", "count(1) as thumbCount")
                .in("commentId", commentIds)
                .groupBy("commentId");

        return this.baseMapper.selectMaps(queryWrapper)
                .stream()
                .map(item -> Map.entry(toLong(item.get("commentId")), toLong(item.get("thumbCount"))))
                .filter(entry -> entry.getKey() != null && entry.getValue() != null)
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, Long::sum));
    }

    @Override
    public List<Long> listThumbedCommentIds(Long userId, List<Long> commentIds) {
        if (userId == null || userId <= 0 || CollUtil.isEmpty(commentIds)) {
            return Collections.emptyList();
        }
        return this.lambdaQuery()
                .select(PictureCommentThumb::getCommentId)
                .eq(PictureCommentThumb::getUserId, userId)
                .in(PictureCommentThumb::getCommentId, commentIds)
                .list()
                .stream()
                .map(PictureCommentThumb::getCommentId)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
    }

    private void validateCommentAndUser(Long commentId, User loginUser) {
        ThrowUtils.throwIf(commentId == null || commentId <= 0, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(loginUser == null || loginUser.getId() == null, ErrorCode.NOT_LOGIN_ERROR);
        PictureComment pictureComment = pictureCommentMapper.selectById(commentId);
        ThrowUtils.throwIf(pictureComment == null, ErrorCode.NOT_FOUND_ERROR, "评论不存在");
    }

    private Long toLong(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (Exception e) {
            return null;
        }
    }
}
