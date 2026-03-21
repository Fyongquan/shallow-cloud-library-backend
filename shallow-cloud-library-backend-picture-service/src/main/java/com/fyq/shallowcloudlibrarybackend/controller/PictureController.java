package com.fyq.shallowcloudlibrarybackend.controller;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fyq.shallowcloudlibrarybackend.annotation.AuthCheck;
import com.fyq.shallowcloudlibrarybackend.api.aliyunai.AliYunAiApi;
import com.fyq.shallowcloudlibrarybackend.api.aliyunai.model.CreateOutPaintingTaskResponse;
import com.fyq.shallowcloudlibrarybackend.api.aliyunai.model.GetOutPaintingTaskResponse;
import com.fyq.shallowcloudlibrarybackend.api.aliyunai.model.GetText2ImageTaskResponse;
import com.fyq.shallowcloudlibrarybackend.api.aliyunai.model.Text2ImageTaskRequest;
import com.fyq.shallowcloudlibrarybackend.api.aliyunai.model.Text2ImageTaskResponse;
import com.fyq.shallowcloudlibrarybackend.api.imagesearch.ImageSearchApiFacade;
import com.fyq.shallowcloudlibrarybackend.api.imagesearch.model.ImageSearchResult;
import com.fyq.shallowcloudlibrarybackend.common.BaseResponse;
import com.fyq.shallowcloudlibrarybackend.common.DeleteRequest;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.common.ResultUtils;
import com.fyq.shallowcloudlibrarybackend.constant.SpaceUserPermissionConstant;
import com.fyq.shallowcloudlibrarybackend.constant.UserConstant;
import com.fyq.shallowcloudlibrarybackend.exception.BusinessException;
import com.fyq.shallowcloudlibrarybackend.exception.ThrowUtils;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.CreatePictureOutPaintingTaskRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.PictureEditByBatchRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.PictureDownloadRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.PictureEditRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.PictureQueryRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.PictureReviewRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.PictureShareRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.PictureUpdateRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.PictureUploadByBatchRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.PictureUploadRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.SearchPictureByColorRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.SearchPictureByPictureRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.Picture;
import com.fyq.shallowcloudlibrarybackend.model.entity.Space;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.enums.PictureReviewStatusEnum;
import com.fyq.shallowcloudlibrarybackend.model.vo.PictureShareVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.PictureTagCategory;
import com.fyq.shallowcloudlibrarybackend.model.vo.PictureInteractVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.PictureVO;
import com.fyq.shallowcloudlibrarybackend.service.PictureCommentService;
import com.fyq.shallowcloudlibrarybackend.service.PictureFavorService;
import com.fyq.shallowcloudlibrarybackend.service.PictureService;
import com.fyq.shallowcloudlibrarybackend.service.ThumbService;
import org.fyq.shallowcloudlibrarybackendserviceclient.model.SpacePermissionCheckRequest;
import org.fyq.shallowcloudlibrarybackendserviceclient.model.SpaceStatsUpdateRequest;
import org.fyq.shallowcloudlibrarybackendserviceclient.service.SpaceFeignClient;
import org.fyq.shallowcloudlibrarybackendserviceclient.service.UserFeignClient;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Arrays;
import java.util.Date;
import java.util.List;

/**
 * 图片控制器
 */
@RestController
@RequestMapping("/picture")
public class PictureController {

    private final PictureService pictureService;
    private final UserFeignClient userFeignClient;
    private final SpaceFeignClient spaceFeignClient;
    private final AliYunAiApi aliYunAiApi;
    private final ThumbService thumbService;
    private final PictureFavorService pictureFavorService;
    private final PictureCommentService pictureCommentService;

    public PictureController(PictureService pictureService, UserFeignClient userFeignClient, SpaceFeignClient spaceFeignClient,
                             AliYunAiApi aliYunAiApi, ThumbService thumbService,
                             PictureFavorService pictureFavorService, PictureCommentService pictureCommentService) {
        this.pictureService = pictureService;
        this.userFeignClient = userFeignClient;
        this.spaceFeignClient = spaceFeignClient;
        this.aliYunAiApi = aliYunAiApi;
        this.thumbService = thumbService;
        this.pictureFavorService = pictureFavorService;
        this.pictureCommentService = pictureCommentService;
    }

    @PostMapping("/upload")
    public BaseResponse<PictureVO> uploadPicture(@RequestPart("file") MultipartFile multipartFile,
                                                 PictureUploadRequest pictureUploadRequest,
                                                 HttpServletRequest request) {
        User loginUser = userFeignClient.getLoginUser(request);
        PictureVO pictureVO = pictureService.uploadPicture(multipartFile, pictureUploadRequest, loginUser);
        return ResultUtils.success(pictureVO);
    }

    @PostMapping("/upload/url")
    public BaseResponse<PictureVO> uploadPictureByUrl(@RequestBody PictureUploadRequest pictureUploadRequest,
                                                      HttpServletRequest request) {
        ThrowUtils.throwIf(pictureUploadRequest == null || StrUtil.isBlank(pictureUploadRequest.getFileUrl()),
                ErrorCode.PARAMS_ERROR);
        User loginUser = userFeignClient.getLoginUser(request);
        PictureVO pictureVO = pictureService.uploadPicture(
                pictureUploadRequest.getFileUrl(), pictureUploadRequest, loginUser);
        return ResultUtils.success(pictureVO);
    }

    @PostMapping("/upload/batch")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Integer> uploadPictureByBatch(@RequestBody PictureUploadByBatchRequest pictureUploadByBatchRequest,
                                                      HttpServletRequest request) {
        ThrowUtils.throwIf(pictureUploadByBatchRequest == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userFeignClient.getLoginUser(request);
        Integer uploadCount = pictureService.uploadPictureByBatch(pictureUploadByBatchRequest, loginUser);
        return ResultUtils.success(uploadCount);
    }

    @PostMapping("delete")
    public BaseResponse<Boolean> deletePicture(@RequestBody DeleteRequest deleteRequest, HttpServletRequest request) {
        if (deleteRequest == null || deleteRequest.getId() == null || deleteRequest.getId() <= 0) {
            return ResultUtils.error(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userFeignClient.getLoginUser(request);
        long id = deleteRequest.getId();
        Picture oldPicture = pictureService.getById(id);
        ThrowUtils.throwIf(oldPicture == null, ErrorCode.NOT_FOUND_ERROR);
        checkPicturePermission(loginUser, oldPicture, SpaceUserPermissionConstant.PICTURE_DELETE);
        boolean result = pictureService.removeById(id);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        Long spaceId = oldPicture.getSpaceId();
        if (spaceId != null) {
            Space space = getSpaceById(spaceId);
            if (space != null) {
                boolean updateSpaceResult = updateSpaceStats(
                        spaceId,
                        Math.max(0L, safeLong(space.getTotalSize()) - safeLong(oldPicture.getPicSize())),
                        Math.max(0L, safeLong(space.getTotalCount()) - 1)
                );
                ThrowUtils.throwIf(!updateSpaceResult, ErrorCode.OPERATION_ERROR);
            }
        }
        return ResultUtils.success(true);
    }

    @PostMapping("/update")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> updatePicture(@RequestBody PictureUpdateRequest pictureUpdateRequest,
                                               HttpServletRequest request) {
        if (pictureUpdateRequest == null || pictureUpdateRequest.getId() <= 0) {
            return ResultUtils.error(ErrorCode.PARAMS_ERROR);
        }
        Picture picture = new Picture();
        BeanUtils.copyProperties(pictureUpdateRequest, picture);
        picture.setTags(JSONUtil.toJsonStr(pictureUpdateRequest.getTags()));
        pictureService.validPicture(picture);
        long id = pictureUpdateRequest.getId();
        Picture oldPicture = pictureService.getById(id);
        ThrowUtils.throwIf(oldPicture == null, ErrorCode.NOT_FOUND_ERROR);
        boolean result = pictureService.updateById(picture);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return ResultUtils.success(true);
    }

    @GetMapping("/get")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Picture> getPictureById(@RequestParam("id") Long id, HttpServletRequest request) {
        ThrowUtils.throwIf(id == null || id <= 0, ErrorCode.PARAMS_ERROR);
        Picture picture = pictureService.getById(id);
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR);
        return ResultUtils.success(picture);
    }

    @GetMapping("/get/vo")
    public BaseResponse<PictureVO> getPictureVOById(@RequestParam("id") Long id,
                                                    @RequestParam(value = "shareCode", required = false) String shareCode,
                                                    HttpServletRequest request) {
        ThrowUtils.throwIf(id == null || id <= 0, ErrorCode.PARAMS_ERROR);
        Picture picture = pictureService.getById(id);
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR);
        Long spaceId = picture.getSpaceId();
        boolean canViewByShareCode = pictureService.verifyPictureShareCode(picture, shareCode);
        if (spaceId != null) {
            if (!canViewByShareCode && !isPublicVisible(picture)) {
                User loginUser = userFeignClient.getLoginUser(request);
                Space space = getSpaceById(spaceId);
                ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
                ThrowUtils.throwIf(!hasSpacePermission(loginUser, spaceId, SpaceUserPermissionConstant.PICTURE_VIEW),
                        ErrorCode.NO_AUTH_ERROR);
            }
        } else {
            checkPublicPictureVisible(picture, request);
        }
        PictureVO pictureVO = pictureService.getPictureVO(picture, request);
        return ResultUtils.success(pictureVO);
    }

    @PostMapping("/list/page")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Page<Picture>> listPictureByPage(@RequestBody PictureQueryRequest pictureQueryRequest) {
        ThrowUtils.throwIf(pictureQueryRequest == null, ErrorCode.PARAMS_ERROR);
        // 管理端图片列表默认查看全部图片，不限制 spaceId 是否为空
        pictureQueryRequest.setNullSpaceId(null);
        long current = pictureQueryRequest.getCurrent();
        long size = pictureQueryRequest.getPageSize();
        Page<Picture> picturePage = pictureService.page(new Page<>(current, size),
                pictureService.getQueryWrapper(pictureQueryRequest));
        return ResultUtils.success(picturePage);
    }

    @PostMapping("/list/page/vo")
    public BaseResponse<Page<PictureVO>> listPictureVOByPage(@RequestBody PictureQueryRequest pictureQueryRequest,
                                                             HttpServletRequest request) {
        long current = pictureQueryRequest.getCurrent();
        long size = pictureQueryRequest.getPageSize();
        ThrowUtils.throwIf(size > 20, ErrorCode.PARAMS_ERROR);
        if (Boolean.TRUE.equals(pictureQueryRequest.getFavorOnly())) {
            User loginUser = userFeignClient.getLoginUser(request);
            pictureQueryRequest.setFavorUserId(loginUser.getId());
        }
        Long spaceId = pictureQueryRequest.getSpaceId();
        if (spaceId == null) {
            pictureQueryRequest.setNullSpaceId(false);
            pictureQueryRequest.setPublicVisibleOnly(true);
        } else {
            User loginUser = userFeignClient.getLoginUser(request);
            Space space = getSpaceById(spaceId);
            ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
            ThrowUtils.throwIf(!hasSpacePermission(loginUser, spaceId, SpaceUserPermissionConstant.PICTURE_VIEW),
                    ErrorCode.NO_AUTH_ERROR);
        }
        Page<Picture> picturePage = pictureService.page(new Page<>(current, size),
                pictureService.getQueryWrapper(pictureQueryRequest));
        Page<PictureVO> pictureVOPage = pictureService.getPictureVOPage(picturePage, request);
        return ResultUtils.success(pictureVOPage);
    }

    @PostMapping("/my/list/page/vo")
    public BaseResponse<Page<PictureVO>> listMyPictureVOByPage(@RequestBody PictureQueryRequest pictureQueryRequest,
                                                               HttpServletRequest request) {
        ThrowUtils.throwIf(pictureQueryRequest == null, ErrorCode.PARAMS_ERROR);
        long current = pictureQueryRequest.getCurrent();
        long size = pictureQueryRequest.getPageSize();
        ThrowUtils.throwIf(size > 20, ErrorCode.PARAMS_ERROR);
        User loginUser = userFeignClient.getLoginUser(request);
        pictureQueryRequest.setUserId(loginUser.getId());
        Page<Picture> picturePage = pictureService.page(new Page<>(current, size),
                pictureService.getQueryWrapper(pictureQueryRequest));
        Page<PictureVO> pictureVOPage = pictureService.getPictureVOPage(picturePage, request);
        return ResultUtils.success(pictureVOPage);
    }

    @PostMapping("/edit")
    public BaseResponse<Boolean> editPicture(@RequestBody PictureEditRequest pictureEditRequest,
                                             HttpServletRequest request) {
        if (pictureEditRequest == null || pictureEditRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        Picture picture = new Picture();
        BeanUtils.copyProperties(pictureEditRequest, picture);
        picture.setTags(JSONUtil.toJsonStr(pictureEditRequest.getTags()));
        if (pictureEditRequest.getPublishToPublic() != null) {
            picture.setPublishToPublic(Boolean.TRUE.equals(pictureEditRequest.getPublishToPublic()) ? 1 : 0);
        }
        picture.setEditTime(new Date());
        pictureService.validPicture(picture);
        User loginUser = userFeignClient.getLoginUser(request);
        long id = pictureEditRequest.getId();
        Picture oldPicture = pictureService.getById(id);
        ThrowUtils.throwIf(oldPicture == null, ErrorCode.NOT_FOUND_ERROR);
        checkPicturePermission(loginUser, oldPicture, SpaceUserPermissionConstant.PICTURE_EDIT);
        picture.setSpaceId(oldPicture.getSpaceId());
        if (picture.getPublishToPublic() == null) {
            picture.setPublishToPublic(oldPicture.getPublishToPublic());
        }
        pictureService.fillReviewParams(picture, loginUser);
        boolean result = pictureService.updateById(picture);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return ResultUtils.success(true);
    }

    @PostMapping("/review")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> doPictureReview(@RequestBody PictureReviewRequest pictureReviewRequest,
                                                 HttpServletRequest request) {
        ThrowUtils.throwIf(pictureReviewRequest == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userFeignClient.getLoginUser(request);
        pictureService.doPictureReview(pictureReviewRequest, loginUser);
        return ResultUtils.success(true);
    }

    @PostMapping("/search/color")
    public BaseResponse<List<PictureVO>> searchPictureByColor(@RequestBody SearchPictureByColorRequest requestBody,
                                                              HttpServletRequest request) {
        ThrowUtils.throwIf(requestBody == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userFeignClient.getLoginUser(request);
        List<PictureVO> pictureVOList = pictureService.searchPictureByColor(
                requestBody.getSpaceId(),
                requestBody.getPicColor(),
                loginUser
        );
        return ResultUtils.success(pictureVOList);
    }

    @PostMapping("/edit/batch")
    public BaseResponse<Boolean> editPictureByBatch(@RequestBody PictureEditByBatchRequest pictureEditByBatchRequest,
                                                    HttpServletRequest request) {
        ThrowUtils.throwIf(pictureEditByBatchRequest == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userFeignClient.getLoginUser(request);
        pictureService.editPictureByBatch(pictureEditByBatchRequest, loginUser);
        return ResultUtils.success(true);
    }

    @PostMapping("/out_painting/create_task")
    public BaseResponse<CreateOutPaintingTaskResponse> createPictureOutPaintingTask(
            @RequestBody CreatePictureOutPaintingTaskRequest createPictureOutPaintingTaskRequest,
            HttpServletRequest request) {
        ThrowUtils.throwIf(createPictureOutPaintingTaskRequest == null
                || createPictureOutPaintingTaskRequest.getPictureId() == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userFeignClient.getLoginUser(request);
        CreateOutPaintingTaskResponse response = pictureService.createPictureOutPaintingTask(
                createPictureOutPaintingTaskRequest, loginUser);
        return ResultUtils.success(response);
    }

    @GetMapping("/out_painting/get_task")
    public BaseResponse<GetOutPaintingTaskResponse> getPictureOutPaintingTask(@RequestParam("taskId") String taskId) {
        ThrowUtils.throwIf(StrUtil.isBlank(taskId), ErrorCode.PARAMS_ERROR);
        GetOutPaintingTaskResponse response = aliYunAiApi.getOutPaintingTask(taskId);
        return ResultUtils.success(response);
    }

    @PostMapping("/text_gen/create_task")
    public BaseResponse<Text2ImageTaskResponse> createPictureByText(@RequestBody Text2ImageTaskRequest text2ImageTaskRequest,
                                                                    HttpServletRequest request) {
        ThrowUtils.throwIf(text2ImageTaskRequest == null || text2ImageTaskRequest.getInput() == null
                        || StrUtil.isBlank(text2ImageTaskRequest.getInput().getPrompt()),
                ErrorCode.PARAMS_ERROR);
        User loginUser = userFeignClient.getLoginUser(request);
        Text2ImageTaskResponse response = pictureService.createText2ImageTask(text2ImageTaskRequest, loginUser);
        return ResultUtils.success(response);
    }

    @GetMapping("/text_gen/get_task")
    public BaseResponse<GetText2ImageTaskResponse> getText2ImageTask(@RequestParam("taskId") String taskId,
                                                                     HttpServletRequest request) {
        ThrowUtils.throwIf(StrUtil.isBlank(taskId), ErrorCode.PARAMS_ERROR);
        userFeignClient.getLoginUser(request);
        GetText2ImageTaskResponse response = aliYunAiApi.getText2ImageTask(taskId);
        return ResultUtils.success(response);
    }

    @PostMapping("/share")
    public BaseResponse<PictureShareVO> createPictureShare(@RequestBody PictureShareRequest pictureShareRequest,
                                                           HttpServletRequest request) {
        ThrowUtils.throwIf(pictureShareRequest == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userFeignClient.getLoginUser(request);
        PictureShareVO pictureShareVO = pictureService.createPictureShare(pictureShareRequest, loginUser);
        return ResultUtils.success(pictureShareVO);
    }

    @PostMapping("/download")
    public BaseResponse<Boolean> consumeDownloadScore(@RequestBody PictureDownloadRequest pictureDownloadRequest,
                                                      HttpServletRequest request) {
        ThrowUtils.throwIf(pictureDownloadRequest == null || pictureDownloadRequest.getPictureId() == null,
                ErrorCode.PARAMS_ERROR);
        User loginUser = userFeignClient.getLoginUser(request);
        Picture picture = pictureService.getById(pictureDownloadRequest.getPictureId());
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR, "\u56fe\u7247\u4e0d\u5b58\u5728");
        Long spaceId = picture.getSpaceId();
        if (spaceId != null) {
            if (!isPublicVisible(picture)) {
                Space space = getSpaceById(spaceId);
                ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "\u7a7a\u95f4\u4e0d\u5b58\u5728");
                ThrowUtils.throwIf(!hasSpacePermission(loginUser, spaceId, SpaceUserPermissionConstant.PICTURE_VIEW),
                        ErrorCode.NO_AUTH_ERROR);
            }
        } else {
            checkPublicPictureVisible(picture, request);
        }
        return ResultUtils.success(true);
    }

    @PostMapping("/search/picture")
    public BaseResponse<List<ImageSearchResult>> searchPictureByPicture(
            @RequestBody SearchPictureByPictureRequest searchPictureByPictureRequest,
            HttpServletRequest request) {
        ThrowUtils.throwIf(searchPictureByPictureRequest == null, ErrorCode.PARAMS_ERROR);
        Long pictureId = searchPictureByPictureRequest.getPictureId();
        ThrowUtils.throwIf(pictureId == null || pictureId <= 0, ErrorCode.PARAMS_ERROR);
        Picture picture = pictureService.getById(pictureId);
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR);
        Long spaceId = picture.getSpaceId();
        if (spaceId != null) {
            if (!isPublicVisible(picture)) {
                User loginUser = userFeignClient.getLoginUser(request);
                Space space = getSpaceById(spaceId);
                ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
                ThrowUtils.throwIf(!hasSpacePermission(loginUser, spaceId, SpaceUserPermissionConstant.PICTURE_VIEW),
                        ErrorCode.NO_AUTH_ERROR);
            }
        } else {
            checkPublicPictureVisible(picture, request);
        }
        List<ImageSearchResult> resultList = ImageSearchApiFacade.searchImage(picture.getUrl());
        return ResultUtils.success(resultList);
    }

    @GetMapping("/interact/status")
    public BaseResponse<PictureInteractVO> getPictureInteractStatus(@RequestParam("pictureId") Long pictureId,
                                                                    HttpServletRequest request) {
        ThrowUtils.throwIf(pictureId == null || pictureId <= 0, ErrorCode.PARAMS_ERROR);
        Picture picture = pictureService.getById(pictureId);
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");
        PictureInteractVO pictureInteractVO = new PictureInteractVO();
        pictureInteractVO.setPictureId(pictureId);
        pictureInteractVO.setThumbCount(thumbService.countByPictureId(pictureId));
        pictureInteractVO.setFavorCount(pictureFavorService.countByPictureId(pictureId));
        pictureInteractVO.setCommentCount(pictureCommentService.countByPictureId(pictureId));
        pictureInteractVO.setThumbed(false);
        pictureInteractVO.setFavored(false);
        try {
            User loginUser = userFeignClient.getLoginUser(request);
            pictureInteractVO.setThumbed(thumbService.hasThumb(pictureId, loginUser.getId()));
            pictureInteractVO.setFavored(pictureFavorService.hasFavor(pictureId, loginUser.getId()));
        } catch (RuntimeException ignored) {
            pictureInteractVO.setThumbed(false);
            pictureInteractVO.setFavored(false);
        }
        return ResultUtils.success(pictureInteractVO);
    }

    @GetMapping("/tag_category")
    public BaseResponse<PictureTagCategory> listPictureTagCategory() {
        PictureTagCategory pictureTagCategory = new PictureTagCategory();
        List<String> tagList = Arrays.asList("热门", "搞笑", "生活", "高清", "艺术", "校园", "背景", "简约", "创意");
        List<String> categoryList = Arrays.asList("模板", "电商", "表情包", "素材", "海报");
        pictureTagCategory.setTagList(tagList);
        pictureTagCategory.setCategoryList(categoryList);
        return ResultUtils.success(pictureTagCategory);
    }

    private void checkPicturePermission(User loginUser, Picture picture, String needPermission) {
        Long spaceId = picture.getSpaceId();
        if (spaceId != null) {
            Space space = getSpaceById(spaceId);
            ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
            ThrowUtils.throwIf(!hasSpacePermission(loginUser, spaceId, needPermission), ErrorCode.NO_AUTH_ERROR);
            return;
        }
        boolean isOwner = loginUser.getId() != null && loginUser.getId().equals(picture.getUserId());
        if (!UserConstant.ADMIN_ROLE.equals(loginUser.getUserRole()) && !isOwner) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
    }

    private Space getSpaceById(Long spaceId) {
        return spaceFeignClient.getById(spaceId);
    }

    private boolean hasSpacePermission(User loginUser, Long spaceId, String permission) {
        SpacePermissionCheckRequest request = new SpacePermissionCheckRequest();
        request.setUserId(loginUser.getId());
        request.setUserRole(loginUser.getUserRole());
        request.setSpaceId(spaceId);
        request.setPermission(permission);
        return Boolean.TRUE.equals(spaceFeignClient.hasPermission(request));
    }

    private boolean updateSpaceStats(Long spaceId, Long totalSize, Long totalCount) {
        SpaceStatsUpdateRequest request = new SpaceStatsUpdateRequest();
        request.setSpaceId(spaceId);
        request.setTotalSize(totalSize);
        request.setTotalCount(totalCount);
        return Boolean.TRUE.equals(spaceFeignClient.updateStats(request));
    }

    private long safeLong(Long value) {
        return value == null ? 0L : value;
    }

    private void checkPublicPictureVisible(Picture picture, HttpServletRequest request) {
        if (isPublicVisible(picture)) {
            return;
        }
        try {
            User loginUser = userFeignClient.getLoginUser(request);
            boolean canView = UserConstant.ADMIN_ROLE.equals(loginUser.getUserRole()) || loginUser.getId().equals(picture.getUserId());
            ThrowUtils.throwIf(!canView, ErrorCode.NO_AUTH_ERROR);
        } catch (RuntimeException e) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
    }

    private boolean isPublicVisible(Picture picture) {
        if (picture == null || picture.getReviewStatus() == null) {
            return false;
        }
        if (picture.getSpaceId() == null) {
            return PictureReviewStatusEnum.PASS.getValue().equals(picture.getReviewStatus());
        }
        return picture.getPublishToPublic() != null
                && picture.getPublishToPublic() == 1
                && PictureReviewStatusEnum.PASS.getValue().equals(picture.getReviewStatus());
    }
}
