package com.fyq.shallowcloudlibrarybackend.controller;

import com.fyq.shallowcloudlibrarybackend.common.BaseResponse;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.common.ResultUtils;
import com.fyq.shallowcloudlibrarybackend.exception.ThrowUtils;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.DoPictureCommentThumbRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.service.PictureCommentThumbService;
import jakarta.servlet.http.HttpServletRequest;
import org.fyq.shallowcloudlibrarybackendserviceclient.service.UserFeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/picture_comment/thumb")
public class PictureCommentThumbController {

    private final PictureCommentThumbService pictureCommentThumbService;

    private final UserFeignClient userFeignClient;

    public PictureCommentThumbController(PictureCommentThumbService pictureCommentThumbService,
                                         UserFeignClient userFeignClient) {
        this.pictureCommentThumbService = pictureCommentThumbService;
        this.userFeignClient = userFeignClient;
    }

    @PostMapping("/do")
    public BaseResponse<Boolean> doThumb(@RequestBody DoPictureCommentThumbRequest requestBody,
                                         HttpServletRequest request) {
        ThrowUtils.throwIf(requestBody == null || requestBody.getCommentId() == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userFeignClient.getLoginUser(request);
        return ResultUtils.success(pictureCommentThumbService.doThumb(requestBody.getCommentId(), loginUser));
    }

    @PostMapping("/undo")
    public BaseResponse<Boolean> undoThumb(@RequestBody DoPictureCommentThumbRequest requestBody,
                                           HttpServletRequest request) {
        ThrowUtils.throwIf(requestBody == null || requestBody.getCommentId() == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userFeignClient.getLoginUser(request);
        return ResultUtils.success(pictureCommentThumbService.undoThumb(requestBody.getCommentId(), loginUser));
    }
}
