package com.fyq.shallowcloudlibrarybackend.controller;

import com.fyq.shallowcloudlibrarybackend.common.BaseResponse;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.common.ResultUtils;
import com.fyq.shallowcloudlibrarybackend.exception.ThrowUtils;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.DoPictureFavorRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.vo.PictureInteractVO;
import com.fyq.shallowcloudlibrarybackend.service.PictureFavorService;
import jakarta.servlet.http.HttpServletRequest;
import org.fyq.shallowcloudlibrarybackendserviceclient.service.UserFeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/picture_favor")
public class PictureFavorController {

    private final PictureFavorService pictureFavorService;

    private final UserFeignClient userFeignClient;

    public PictureFavorController(PictureFavorService pictureFavorService, UserFeignClient userFeignClient) {
        this.pictureFavorService = pictureFavorService;
        this.userFeignClient = userFeignClient;
    }

    @PostMapping("/do")
    public BaseResponse<Boolean> doFavor(@RequestBody DoPictureFavorRequest requestBody, HttpServletRequest request) {
        ThrowUtils.throwIf(requestBody == null || requestBody.getPictureId() == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userFeignClient.getLoginUser(request);
        boolean result = pictureFavorService.doFavor(requestBody.getPictureId(), loginUser);
        return ResultUtils.success(result);
    }

    @PostMapping("/undo")
    public BaseResponse<Boolean> undoFavor(@RequestBody DoPictureFavorRequest requestBody, HttpServletRequest request) {
        ThrowUtils.throwIf(requestBody == null || requestBody.getPictureId() == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userFeignClient.getLoginUser(request);
        boolean result = pictureFavorService.undoFavor(requestBody.getPictureId(), loginUser);
        return ResultUtils.success(result);
    }

    @GetMapping("/status")
    public BaseResponse<PictureInteractVO> getFavorStatus(@RequestParam("pictureId") Long pictureId,
                                                          HttpServletRequest request) {
        ThrowUtils.throwIf(pictureId == null || pictureId <= 0, ErrorCode.PARAMS_ERROR);
        PictureInteractVO pictureInteractVO = new PictureInteractVO();
        pictureInteractVO.setPictureId(pictureId);
        pictureInteractVO.setFavorCount(pictureFavorService.countByPictureId(pictureId));
        pictureInteractVO.setFavored(false);
        try {
            User loginUser = userFeignClient.getLoginUser(request);
            pictureInteractVO.setFavored(pictureFavorService.hasFavor(pictureId, loginUser.getId()));
        } catch (RuntimeException ignored) {
            pictureInteractVO.setFavored(false);
        }
        return ResultUtils.success(pictureInteractVO);
    }
}
