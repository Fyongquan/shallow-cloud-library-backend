package com.fyq.shallowcloudlibrarybackend.controller;

import com.fyq.shallowcloudlibrarybackend.common.BaseResponse;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.common.ResultUtils;
import com.fyq.shallowcloudlibrarybackend.exception.ThrowUtils;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.DoThumbRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.vo.PictureInteractVO;
import com.fyq.shallowcloudlibrarybackend.service.ThumbService;
import jakarta.servlet.http.HttpServletRequest;
import org.fyq.shallowcloudlibrarybackendserviceclient.service.UserFeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/thumb")
public class ThumbController {

    private final ThumbService thumbService;

    private final UserFeignClient userFeignClient;

    public ThumbController(ThumbService thumbService, UserFeignClient userFeignClient) {
        this.thumbService = thumbService;
        this.userFeignClient = userFeignClient;
    }

    @PostMapping("/do")
    public BaseResponse<Boolean> doThumb(@RequestBody DoThumbRequest doThumbRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(doThumbRequest == null || doThumbRequest.getPictureId() == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userFeignClient.getLoginUser(request);
        boolean result = thumbService.doThumb(doThumbRequest.getPictureId(), loginUser);
        return ResultUtils.success(result);
    }

    @PostMapping("/undo")
    public BaseResponse<Boolean> undoThumb(@RequestBody DoThumbRequest doThumbRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(doThumbRequest == null || doThumbRequest.getPictureId() == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userFeignClient.getLoginUser(request);
        boolean result = thumbService.undoThumb(doThumbRequest.getPictureId(), loginUser);
        return ResultUtils.success(result);
    }

    @GetMapping("/status")
    public BaseResponse<PictureInteractVO> getThumbStatus(@RequestParam("pictureId") Long pictureId,
                                                          HttpServletRequest request) {
        ThrowUtils.throwIf(pictureId == null || pictureId <= 0, ErrorCode.PARAMS_ERROR);
        PictureInteractVO pictureInteractVO = new PictureInteractVO();
        pictureInteractVO.setPictureId(pictureId);
        pictureInteractVO.setThumbCount(thumbService.countByPictureId(pictureId));
        pictureInteractVO.setThumbed(false);
        try {
            User loginUser = userFeignClient.getLoginUser(request);
            pictureInteractVO.setThumbed(thumbService.hasThumb(pictureId, loginUser.getId()));
        } catch (RuntimeException ignored) {
            pictureInteractVO.setThumbed(false);
        }
        return ResultUtils.success(pictureInteractVO);
    }
}
