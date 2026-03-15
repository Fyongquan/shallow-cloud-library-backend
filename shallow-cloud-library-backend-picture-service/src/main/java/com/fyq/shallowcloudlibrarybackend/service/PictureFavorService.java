package com.fyq.shallowcloudlibrarybackend.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.fyq.shallowcloudlibrarybackend.model.entity.PictureFavor;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;

public interface PictureFavorService extends IService<PictureFavor> {

    boolean doFavor(Long pictureId, User loginUser);

    boolean undoFavor(Long pictureId, User loginUser);

    boolean hasFavor(Long pictureId, Long userId);

    long countByPictureId(Long pictureId);
}
