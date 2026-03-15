package com.fyq.shallowcloudlibrarybackend.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.fyq.shallowcloudlibrarybackend.model.entity.Thumb;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;

public interface ThumbService extends IService<Thumb> {

    boolean doThumb(Long pictureId, User loginUser);

    boolean undoThumb(Long pictureId, User loginUser);

    boolean hasThumb(Long pictureId, Long userId);

    long countByPictureId(Long pictureId);
}
