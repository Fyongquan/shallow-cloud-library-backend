package com.fyq.shallowcloudlibrarybackend.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.fyq.shallowcloudlibrarybackend.model.entity.PictureCommentThumb;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;

import java.util.List;
import java.util.Map;

public interface PictureCommentThumbService extends IService<PictureCommentThumb> {

    boolean doThumb(Long commentId, User loginUser);

    boolean undoThumb(Long commentId, User loginUser);

    boolean hasThumb(Long commentId, Long userId);

    long countByCommentId(Long commentId);

    Map<Long, Long> countByCommentIds(List<Long> commentIds);

    List<Long> listThumbedCommentIds(Long userId, List<Long> commentIds);
}
