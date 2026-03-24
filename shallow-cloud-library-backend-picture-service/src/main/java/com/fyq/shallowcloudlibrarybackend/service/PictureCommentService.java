package com.fyq.shallowcloudlibrarybackend.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.PictureCommentQueryRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.PictureComment;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.vo.PictureCommentVO;

public interface PictureCommentService extends IService<PictureComment> {

    PictureCommentVO addComment(Long pictureId, Long parentId, Long replyUserId, String content, User loginUser);

    boolean deleteComment(Long commentId, User loginUser);

    PictureCommentVO editComment(Long commentId, String content, User loginUser);

    Page<PictureCommentVO> listCommentVOByPage(PictureCommentQueryRequest queryRequest, Long loginUserId);

    long countByPictureId(Long pictureId);
}
