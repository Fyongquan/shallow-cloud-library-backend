package com.fyq.shallowcloudlibrarybackend.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fyq.shallowcloudlibrarybackend.common.BaseResponse;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.common.ResultUtils;
import com.fyq.shallowcloudlibrarybackend.exception.ThrowUtils;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.PictureCommentAddRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.PictureCommentDeleteRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.PictureCommentEditRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.PictureCommentQueryRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.vo.PictureCommentVO;
import com.fyq.shallowcloudlibrarybackend.service.PictureCommentService;
import jakarta.servlet.http.HttpServletRequest;
import org.fyq.shallowcloudlibrarybackendserviceclient.service.UserFeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/picture_comment")
public class PictureCommentController {

    private final PictureCommentService pictureCommentService;

    private final UserFeignClient userFeignClient;

    public PictureCommentController(PictureCommentService pictureCommentService, UserFeignClient userFeignClient) {
        this.pictureCommentService = pictureCommentService;
        this.userFeignClient = userFeignClient;
    }

    @PostMapping("/add")
    public BaseResponse<PictureCommentVO> addComment(@RequestBody PictureCommentAddRequest addRequest,
                                                     HttpServletRequest request) {
        ThrowUtils.throwIf(addRequest == null || addRequest.getPictureId() == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userFeignClient.getLoginUser(request);
        PictureCommentVO pictureCommentVO = pictureCommentService.addComment(
                addRequest.getPictureId(),
                addRequest.getParentId(),
                addRequest.getReplyUserId(),
                addRequest.getContent(),
                loginUser);
        return ResultUtils.success(pictureCommentVO);
    }

    @PostMapping("/edit")
    public BaseResponse<PictureCommentVO> editComment(@RequestBody PictureCommentEditRequest editRequest,
                                                      HttpServletRequest request) {
        ThrowUtils.throwIf(editRequest == null || editRequest.getId() == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userFeignClient.getLoginUser(request);
        PictureCommentVO pictureCommentVO = pictureCommentService.editComment(
                editRequest.getId(),
                editRequest.getContent(),
                loginUser);
        return ResultUtils.success(pictureCommentVO);
    }

    @PostMapping("/delete")
    public BaseResponse<Boolean> deleteComment(@RequestBody PictureCommentDeleteRequest deleteRequest,
                                               HttpServletRequest request) {
        ThrowUtils.throwIf(deleteRequest == null || deleteRequest.getId() == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userFeignClient.getLoginUser(request);
        boolean result = pictureCommentService.deleteComment(deleteRequest.getId(), loginUser);
        return ResultUtils.success(result);
    }

    @PostMapping("/list/page/vo")
    public BaseResponse<Page<PictureCommentVO>> listCommentVOByPage(@RequestBody PictureCommentQueryRequest queryRequest,
                                                                     HttpServletRequest request) {
        ThrowUtils.throwIf(queryRequest == null, ErrorCode.PARAMS_ERROR);
        Long loginUserId = null;
        try {
            User loginUser = userFeignClient.getLoginUser(request);
            loginUserId = loginUser.getId();
        } catch (RuntimeException ignored) {
            loginUserId = null;
        }
        Page<PictureCommentVO> voPage = pictureCommentService.listCommentVOByPage(queryRequest, loginUserId);
        return ResultUtils.success(voPage);
    }
}
