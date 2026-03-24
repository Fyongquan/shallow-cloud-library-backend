package com.fyq.shallowcloudlibrarybackend.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.constant.UserConstant;
import com.fyq.shallowcloudlibrarybackend.exception.ThrowUtils;
import com.fyq.shallowcloudlibrarybackend.manager.UserMessageManager;
import com.fyq.shallowcloudlibrarybackend.mapper.PictureCommentMapper;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.PictureCommentQueryRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.Picture;
import com.fyq.shallowcloudlibrarybackend.model.entity.PictureComment;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.vo.PictureCommentVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.UserVO;
import com.fyq.shallowcloudlibrarybackend.service.PictureCommentService;
import com.fyq.shallowcloudlibrarybackend.service.PictureCommentThumbService;
import com.fyq.shallowcloudlibrarybackend.service.PictureService;
import org.fyq.shallowcloudlibrarybackendserviceclient.service.UserFeignClient;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ZSetOperations;
import org.springframework.stereotype.Service;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class PictureCommentServiceImpl extends ServiceImpl<PictureCommentMapper, PictureComment> implements PictureCommentService {

    private static final int MAX_COMMENT_CONTENT_LENGTH = 500;
    private static final int MAX_PAGE_SIZE = 50;
    private static final long ROOT_PARENT_ID = 0L;
    private static final int MAX_COMMENT_LEVEL = 3;

    private static final String COMMENT_ROOT_ZSET_KEY_PREFIX = "picture:comment:root:";
    private static final String COMMENT_CHILD_ZSET_KEY_PREFIX = "picture:comment:child:";

    private final PictureService pictureService;

    private final UserFeignClient userFeignClient;

    private final UserMessageManager userMessageManager;

    private final StringRedisTemplate stringRedisTemplate;

    private final PictureCommentThumbService pictureCommentThumbService;

    public PictureCommentServiceImpl(PictureService pictureService,
                                     UserFeignClient userFeignClient,
                                     UserMessageManager userMessageManager,
                                     StringRedisTemplate stringRedisTemplate,
                                     PictureCommentThumbService pictureCommentThumbService) {
        this.pictureService = pictureService;
        this.userFeignClient = userFeignClient;
        this.userMessageManager = userMessageManager;
        this.stringRedisTemplate = stringRedisTemplate;
        this.pictureCommentThumbService = pictureCommentThumbService;
    }

    @Override
    public PictureCommentVO addComment(Long pictureId, Long parentId, Long replyUserId, String content, User loginUser) {
        Picture picture = validatePictureAndUser(pictureId, loginUser);
        String safeContent = validateAndNormalizeContent(content);

        long normalizedParentId = normalizeParentId(parentId);
        long normalizedRootId = ROOT_PARENT_ID;
        Long normalizedReplyUserId = null;
        PictureComment parentComment = null;

        if (normalizedParentId > ROOT_PARENT_ID) {
            parentComment = this.getById(normalizedParentId);
            ThrowUtils.throwIf(parentComment == null, ErrorCode.NOT_FOUND_ERROR, "父评论不存在");
            ThrowUtils.throwIf(!Objects.equals(parentComment.getPictureId(), pictureId), ErrorCode.PARAMS_ERROR, "父评论不属于当前图片");

            int parentLevel = getCommentLevel(parentComment);
            ThrowUtils.throwIf(parentLevel >= MAX_COMMENT_LEVEL, ErrorCode.PARAMS_ERROR, "最多支持三级评论");

            normalizedRootId = parentComment.getRootId() != null && parentComment.getRootId() > ROOT_PARENT_ID
                    ? parentComment.getRootId()
                    : parentComment.getId();

            normalizedReplyUserId = normalizeReplyUserId(replyUserId, parentComment);
        }

        PictureComment pictureComment = new PictureComment();
        pictureComment.setPictureId(pictureId);
        pictureComment.setUserId(loginUser.getId());
        pictureComment.setParentId(normalizedParentId);
        pictureComment.setRootId(normalizedRootId);
        pictureComment.setReplyUserId(normalizedReplyUserId);
        pictureComment.setContent(safeContent);

        boolean result = this.save(pictureComment);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR, "发表评论失败");

        syncCacheOnAdd(pictureComment);
        userMessageManager.sendCommentNotification(picture, loginUser.getId(), pictureComment.getId(), pictureComment.getContent());
        if (parentComment != null
                && normalizedReplyUserId != null
                && !Objects.equals(normalizedReplyUserId, picture.getUserId())) {
            userMessageManager.sendReplyCommentNotification(
                    picture,
                    loginUser.getId(),
                    pictureComment.getId(),
                    pictureComment.getContent(),
                    normalizedReplyUserId
            );
        }

        return getCommentVOById(pictureComment.getId(), loginUser.getId());
    }

    @Override
    public boolean deleteComment(Long commentId, User loginUser) {
        ThrowUtils.throwIf(commentId == null || commentId <= 0, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(loginUser == null || loginUser.getId() == null, ErrorCode.NOT_LOGIN_ERROR);

        PictureComment pictureComment = this.getById(commentId);
        ThrowUtils.throwIf(pictureComment == null, ErrorCode.NOT_FOUND_ERROR, "评论不存在");

        boolean canDelete = Objects.equals(pictureComment.getUserId(), loginUser.getId())
                || UserConstant.ADMIN_ROLE.equals(loginUser.getUserRole());
        ThrowUtils.throwIf(!canDelete, ErrorCode.NO_AUTH_ERROR, "无权限删除该评论");

        List<PictureComment> toDeleteComments = collectCommentAndDescendants(commentId);
        if (CollUtil.isEmpty(toDeleteComments)) {
            return true;
        }

        List<Long> idList = toDeleteComments.stream().map(PictureComment::getId).collect(Collectors.toList());
        boolean removed = this.removeByIds(idList);
        ThrowUtils.throwIf(!removed, ErrorCode.OPERATION_ERROR, "删除评论失败");

        toDeleteComments.forEach(this::syncCacheOnDelete);
        return true;
    }

    @Override
    public PictureCommentVO editComment(Long commentId, String content, User loginUser) {
        ThrowUtils.throwIf(commentId == null || commentId <= 0, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(loginUser == null || loginUser.getId() == null, ErrorCode.NOT_LOGIN_ERROR);

        PictureComment oldComment = this.getById(commentId);
        ThrowUtils.throwIf(oldComment == null, ErrorCode.NOT_FOUND_ERROR, "评论不存在");

        boolean canEdit = Objects.equals(oldComment.getUserId(), loginUser.getId())
                || UserConstant.ADMIN_ROLE.equals(loginUser.getUserRole());
        ThrowUtils.throwIf(!canEdit, ErrorCode.NO_AUTH_ERROR, "无权限编辑该评论");

        String safeContent = validateAndNormalizeContent(content);

        PictureComment updateComment = new PictureComment();
        updateComment.setId(commentId);
        updateComment.setContent(safeContent);
        boolean updated = this.updateById(updateComment);
        ThrowUtils.throwIf(!updated, ErrorCode.OPERATION_ERROR, "编辑评论失败");

        return getCommentVOById(commentId, loginUser.getId());
    }

    @Override
    public Page<PictureCommentVO> listCommentVOByPage(PictureCommentQueryRequest queryRequest, Long loginUserId) {
        ThrowUtils.throwIf(queryRequest == null || queryRequest.getPictureId() == null
                || queryRequest.getPictureId() <= 0, ErrorCode.PARAMS_ERROR);

        Long pictureId = queryRequest.getPictureId();
        ThrowUtils.throwIf(pictureService.getById(pictureId) == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");

        long current = Math.max(1, queryRequest.getCurrent());
        long pageSize = Math.max(1, Math.min(MAX_PAGE_SIZE, queryRequest.getPageSize()));

        long totalRootCount = getRootCountAndWarmCache(pictureId);
        Page<PictureCommentVO> voPage = new Page<>(current, pageSize, totalRootCount);
        if (totalRootCount <= 0) {
            voPage.setRecords(Collections.emptyList());
            return voPage;
        }

        List<Long> rootIds = getRootIdsByPage(pictureId, current, pageSize);
        if (CollUtil.isEmpty(rootIds)) {
            voPage.setRecords(Collections.emptyList());
            return voPage;
        }

        List<PictureComment> commentList = this.lambdaQuery()
                .eq(PictureComment::getPictureId, pictureId)
                .and(wrapper -> wrapper.in(PictureComment::getId, rootIds)
                        .or()
                        .in(PictureComment::getRootId, rootIds))
                .list();

        if (CollUtil.isEmpty(commentList)) {
            voPage.setRecords(Collections.emptyList());
            return voPage;
        }

        List<Long> commentIdList = commentList.stream().map(PictureComment::getId).collect(Collectors.toList());
        Map<Long, Long> thumbCountMap = pictureCommentThumbService.countByCommentIds(commentIdList);
        Set<Long> thumbedCommentIdSet = new HashSet<>(
                pictureCommentThumbService.listThumbedCommentIds(loginUserId, commentIdList)
        );

        Map<Long, PictureCommentVO> commentVOMap = buildCommentVOMap(commentList, thumbCountMap, thumbedCommentIdSet);
        Set<Long> selectedIdSet = commentList.stream().map(PictureComment::getId).collect(Collectors.toSet());

        List<PictureCommentVO> rootVOList = new ArrayList<>();
        for (Long rootId : rootIds) {
            PictureCommentVO rootVO = commentVOMap.get(rootId);
            if (rootVO == null) {
                continue;
            }
            fillChildren(rootVO, commentVOMap, selectedIdSet, 2);
            rootVOList.add(rootVO);
        }

        voPage.setRecords(rootVOList);
        return voPage;
    }

    @Override
    public long countByPictureId(Long pictureId) {
        if (pictureId == null || pictureId <= 0) {
            return 0L;
        }
        return this.lambdaQuery()
                .eq(PictureComment::getPictureId, pictureId)
                .count();
    }

    private Picture validatePictureAndUser(Long pictureId, User loginUser) {
        ThrowUtils.throwIf(pictureId == null || pictureId <= 0, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(loginUser == null || loginUser.getId() == null, ErrorCode.NOT_LOGIN_ERROR);
        Picture picture = pictureService.getById(pictureId);
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");
        return picture;
    }

    private String validateAndNormalizeContent(String content) {
        ThrowUtils.throwIf(StrUtil.isBlank(content), ErrorCode.PARAMS_ERROR, "评论内容不能为空");
        ThrowUtils.throwIf(content.length() > MAX_COMMENT_CONTENT_LENGTH, ErrorCode.PARAMS_ERROR, "评论内容过长");
        return content.trim();
    }

    private long normalizeParentId(Long parentId) {
        if (parentId == null || parentId <= ROOT_PARENT_ID) {
            return ROOT_PARENT_ID;
        }
        return parentId;
    }

    private Long normalizeReplyUserId(Long replyUserId, PictureComment parentComment) {
        Long targetUserId = replyUserId;
        if (targetUserId == null || targetUserId <= 0) {
            targetUserId = parentComment.getUserId();
        }
        ThrowUtils.throwIf(targetUserId == null || targetUserId <= 0, ErrorCode.PARAMS_ERROR, "回复目标用户无效");
        User targetUser = userFeignClient.getById(targetUserId);
        ThrowUtils.throwIf(targetUser == null, ErrorCode.NOT_FOUND_ERROR, "回复目标用户不存在");
        return targetUserId;
    }

    private int getCommentLevel(PictureComment comment) {
        if (comment == null) {
            return 0;
        }
        if (comment.getParentId() == null || comment.getParentId() <= ROOT_PARENT_ID) {
            return 1;
        }
        PictureComment parentComment = this.getById(comment.getParentId());
        if (parentComment == null) {
            return 2;
        }
        return getCommentLevel(parentComment) + 1;
    }

    private PictureCommentVO getCommentVOById(Long commentId, Long loginUserId) {
        PictureComment comment = this.getById(commentId);
        ThrowUtils.throwIf(comment == null, ErrorCode.NOT_FOUND_ERROR, "?????");
        Map<Long, Long> thumbCountMap = new HashMap<>();
        thumbCountMap.put(commentId, pictureCommentThumbService.countByCommentId(commentId));
        Set<Long> thumbedCommentIdSet = new HashSet<>();
        if (loginUserId != null && loginUserId > 0
                && pictureCommentThumbService.hasThumb(commentId, loginUserId)) {
            thumbedCommentIdSet.add(commentId);
        }
        Map<Long, PictureCommentVO> voMap = buildCommentVOMap(
                Collections.singletonList(comment),
                thumbCountMap,
                thumbedCommentIdSet
        );
        return voMap.get(commentId);
    }

    private Map<Long, PictureCommentVO> buildCommentVOMap(List<PictureComment> comments,
                                                          Map<Long, Long> thumbCountMap,
                                                          Set<Long> thumbedCommentIdSet) {
        if (CollUtil.isEmpty(comments)) {
            return Collections.emptyMap();
        }
        Set<Long> userIdSet = new HashSet<>();
        comments.forEach(comment -> {
            if (comment.getUserId() != null && comment.getUserId() > 0) {
                userIdSet.add(comment.getUserId());
            }
            if (comment.getReplyUserId() != null && comment.getReplyUserId() > 0) {
                userIdSet.add(comment.getReplyUserId());
            }
        });

        List<User> userList = userIdSet.isEmpty() ? Collections.emptyList() : userFeignClient.listByIds(userIdSet);
        if (userList == null) {
            userList = Collections.emptyList();
        }

        Map<Long, UserVO> userVOMap = userList.stream()
                .collect(Collectors.toMap(User::getId, userFeignClient::getUserVO, (a, b) -> a));

        Map<Long, PictureCommentVO> result = new HashMap<>();
        comments.forEach(comment -> {
            PictureCommentVO vo = PictureCommentVO.objToVo(comment);
            vo.setUser(userVOMap.get(comment.getUserId()));
            vo.setReplyUser(userVOMap.get(comment.getReplyUserId()));
            vo.setChildren(new ArrayList<>());
            Long currentCommentId = comment.getId();
            vo.setThumbCount(thumbCountMap == null ? 0L : thumbCountMap.getOrDefault(currentCommentId, 0L));
            vo.setThumbed(currentCommentId != null
                    && thumbedCommentIdSet != null
                    && thumbedCommentIdSet.contains(currentCommentId));
            result.put(comment.getId(), vo);
        });
        return result;
    }

    private void fillChildren(PictureCommentVO parentVO,
                              Map<Long, PictureCommentVO> commentVOMap,
                              Set<Long> selectedIdSet,
                              int nextLevel) {
        if (parentVO == null || nextLevel > MAX_COMMENT_LEVEL) {
            return;
        }
        List<Long> childIds = getChildIds(parentVO.getId(), selectedIdSet);
        if (CollUtil.isEmpty(childIds)) {
            parentVO.setChildren(Collections.emptyList());
            return;
        }

        List<PictureCommentVO> children = childIds.stream()
                .map(commentVOMap::get)
                .filter(Objects::nonNull)
                .collect(Collectors.toList());
        parentVO.setChildren(children);

        if (nextLevel >= MAX_COMMENT_LEVEL) {
            children.forEach(item -> item.setChildren(Collections.emptyList()));
            return;
        }
        children.forEach(child -> fillChildren(child, commentVOMap, selectedIdSet, nextLevel + 1));
    }

    private List<Long> getRootIdsByPage(Long pictureId, long current, long pageSize) {
        String key = rootKey(pictureId);
        long start = (current - 1) * pageSize;
        long end = start + pageSize - 1;

        Set<String> idSet = stringRedisTemplate.opsForZSet().reverseRange(key, start, end);
        if (CollUtil.isEmpty(idSet)) {
            warmRootCacheFromDb(pictureId);
            idSet = stringRedisTemplate.opsForZSet().reverseRange(key, start, end);
        }
        if (CollUtil.isEmpty(idSet)) {
            return Collections.emptyList();
        }
        return idSet.stream().map(this::toLong).filter(Objects::nonNull).collect(Collectors.toList());
    }

    private long getRootCountAndWarmCache(Long pictureId) {
        String key = rootKey(pictureId);
        Long cacheCount = stringRedisTemplate.opsForZSet().zCard(key);
        if (cacheCount != null && cacheCount > 0) {
            return cacheCount;
        }
        long dbCount = this.lambdaQuery()
                .eq(PictureComment::getPictureId, pictureId)
                .eq(PictureComment::getParentId, ROOT_PARENT_ID)
                .count();
        if (dbCount > 0) {
            warmRootCacheFromDb(pictureId);
            Long warmCount = stringRedisTemplate.opsForZSet().zCard(key);
            return warmCount == null ? dbCount : warmCount;
        }
        return 0L;
    }

    private void warmRootCacheFromDb(Long pictureId) {
        List<PictureComment> rootComments = this.lambdaQuery()
                .eq(PictureComment::getPictureId, pictureId)
                .eq(PictureComment::getParentId, ROOT_PARENT_ID)
                .orderByDesc(PictureComment::getCreateTime)
                .list();
        if (CollUtil.isEmpty(rootComments)) {
            return;
        }
        String key = rootKey(pictureId);
        ZSetOperations<String, String> zSetOps = stringRedisTemplate.opsForZSet();
        rootComments.forEach(comment -> zSetOps.add(key, String.valueOf(comment.getId()), toScore(comment)));
    }

    private List<Long> getChildIds(Long parentId, Set<Long> selectedIdSet) {
        String key = childKey(parentId);
        Set<String> idSet = stringRedisTemplate.opsForZSet().reverseRange(key, 0, -1);
        if (CollUtil.isEmpty(idSet)) {
            warmChildCacheFromDb(parentId);
            idSet = stringRedisTemplate.opsForZSet().reverseRange(key, 0, -1);
        }
        if (CollUtil.isEmpty(idSet)) {
            return Collections.emptyList();
        }
        return idSet.stream()
                .map(this::toLong)
                .filter(Objects::nonNull)
                .filter(selectedIdSet::contains)
                .collect(Collectors.toList());
    }

    private void warmChildCacheFromDb(Long parentId) {
        List<PictureComment> children = this.lambdaQuery()
                .eq(PictureComment::getParentId, parentId)
                .orderByDesc(PictureComment::getCreateTime)
                .list();
        if (CollUtil.isEmpty(children)) {
            return;
        }
        String key = childKey(parentId);
        ZSetOperations<String, String> zSetOps = stringRedisTemplate.opsForZSet();
        children.forEach(comment -> zSetOps.add(key, String.valueOf(comment.getId()), toScore(comment)));
    }

    private List<PictureComment> collectCommentAndDescendants(Long commentId) {
        PictureComment root = this.getById(commentId);
        if (root == null) {
            return Collections.emptyList();
        }
        List<PictureComment> result = new ArrayList<>();
        result.add(root);

        ArrayDeque<Long> queue = new ArrayDeque<>();
        queue.add(commentId);
        while (!queue.isEmpty()) {
            Long parentId = queue.poll();
            List<PictureComment> children = this.lambdaQuery()
                    .eq(PictureComment::getParentId, parentId)
                    .list();
            if (CollUtil.isEmpty(children)) {
                continue;
            }
            result.addAll(children);
            children.forEach(item -> queue.add(item.getId()));
        }
        return result;
    }

    private void syncCacheOnAdd(PictureComment comment) {
        if (comment == null || comment.getId() == null) {
            return;
        }
        ZSetOperations<String, String> zSetOps = stringRedisTemplate.opsForZSet();
        if (comment.getParentId() == null || comment.getParentId() <= ROOT_PARENT_ID) {
            zSetOps.add(rootKey(comment.getPictureId()), String.valueOf(comment.getId()), toScore(comment));
            return;
        }
        zSetOps.add(childKey(comment.getParentId()), String.valueOf(comment.getId()), toScore(comment));
    }

    private void syncCacheOnDelete(PictureComment comment) {
        if (comment == null || comment.getId() == null) {
            return;
        }
        if (comment.getParentId() == null || comment.getParentId() <= ROOT_PARENT_ID) {
            stringRedisTemplate.opsForZSet().remove(rootKey(comment.getPictureId()), String.valueOf(comment.getId()));
        } else {
            stringRedisTemplate.opsForZSet().remove(childKey(comment.getParentId()), String.valueOf(comment.getId()));
        }
        stringRedisTemplate.delete(childKey(comment.getId()));
    }

    private Double toScore(PictureComment comment) {
        long timeMillis = comment.getCreateTime() == null ? System.currentTimeMillis() : comment.getCreateTime().getTime();
        long suffix = comment.getId() == null ? 0L : Math.abs(comment.getId() % 1000);
        return timeMillis + suffix / 1000D;
    }

    private String rootKey(Long pictureId) {
        return COMMENT_ROOT_ZSET_KEY_PREFIX + pictureId;
    }

    private String childKey(Long parentId) {
        return COMMENT_CHILD_ZSET_KEY_PREFIX + parentId;
    }

    private Long toLong(String value) {
        try {
            return Long.parseLong(value);
        } catch (Exception e) {
            return null;
        }
    }
}
