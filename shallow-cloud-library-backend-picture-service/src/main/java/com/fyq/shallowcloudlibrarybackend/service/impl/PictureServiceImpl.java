package com.fyq.shallowcloudlibrarybackend.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.date.DateUtil;
import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.core.util.URLUtil;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fyq.shallowcloudlibrarybackend.api.aliyunai.AliYunAiApi;
import com.fyq.shallowcloudlibrarybackend.api.aliyunai.model.CreateOutPaintingTaskRequest;
import com.fyq.shallowcloudlibrarybackend.api.aliyunai.model.CreateOutPaintingTaskResponse;
import com.fyq.shallowcloudlibrarybackend.api.aliyunai.model.Text2ImageTaskRequest;
import com.fyq.shallowcloudlibrarybackend.api.aliyunai.model.Text2ImageTaskResponse;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.constant.ScoreConstant;
import com.fyq.shallowcloudlibrarybackend.constant.SpaceUserPermissionConstant;
import com.fyq.shallowcloudlibrarybackend.constant.UserConstant;
import com.fyq.shallowcloudlibrarybackend.exception.BusinessException;
import com.fyq.shallowcloudlibrarybackend.exception.ThrowUtils;
import com.fyq.shallowcloudlibrarybackend.manager.FileManager;
import com.fyq.shallowcloudlibrarybackend.manager.UserMessageManager;
import com.fyq.shallowcloudlibrarybackend.mapper.PictureMapper;
import com.fyq.shallowcloudlibrarybackend.model.dto.file.UploadPictureResult;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.CreatePictureOutPaintingTaskRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.PictureEditByBatchRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.PictureQueryRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.PictureReviewRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.PictureShareRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.PictureUploadByBatchRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.picture.PictureUploadRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.UserScoreChangeRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.Picture;
import com.fyq.shallowcloudlibrarybackend.model.entity.Space;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.enums.PictureReviewStatusEnum;
import com.fyq.shallowcloudlibrarybackend.model.vo.PictureShareVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.PictureVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.UserVO;
import com.fyq.shallowcloudlibrarybackend.service.PictureService;
import com.fyq.shallowcloudlibrarybackend.utils.ByteArrayMultipartFile;
import com.fyq.shallowcloudlibrarybackend.utils.ColorSimilarUtils;
import com.fyq.shallowcloudlibrarybackend.utils.PictureShareUtils;
import org.fyq.shallowcloudlibrarybackendserviceclient.model.SpacePermissionCheckRequest;
import org.fyq.shallowcloudlibrarybackendserviceclient.model.SpacePermissionListRequest;
import org.fyq.shallowcloudlibrarybackendserviceclient.model.SpaceStatsUpdateRequest;
import org.fyq.shallowcloudlibrarybackendserviceclient.service.SpaceFeignClient;
import org.fyq.shallowcloudlibrarybackendserviceclient.service.UserFeignClient;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletRequest;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * @ClassName PictureServiceImpl
 * @Description 图片服务实现类
 * @Author FuYongquan
 * @Date 2025/10/12 22:09
 * @Version 1.0
 */
@Service
public class PictureServiceImpl extends ServiceImpl<PictureMapper, Picture>
        implements PictureService {

    private static final int MAX_SHARE_EXPIRE_DAYS = 30;

    private final FileManager fileManager;
    private final UserFeignClient userFeignClient;
    private final SpaceFeignClient spaceFeignClient;
    private final AliYunAiApi aliYunAiApi;
    private final UserMessageManager userMessageManager;

    @Value("${picture.share.secret:shallow-cloud-library-share-secret}")
    private String pictureShareSecret;

    @Value("${picture.share.defaultExpireDays:7}")
    private Integer defaultShareExpireDays;

    public PictureServiceImpl(FileManager fileManager, UserFeignClient userFeignClient,
                              SpaceFeignClient spaceFeignClient, AliYunAiApi aliYunAiApi,
                              UserMessageManager userMessageManager) {
        this.fileManager = fileManager;
        this.userFeignClient = userFeignClient;
        this.spaceFeignClient = spaceFeignClient;
        this.aliYunAiApi = aliYunAiApi;
        this.userMessageManager = userMessageManager;
    }


    /**
     * @param multipartfile:
     * @param pictureUploadRequest:
     * @param loginUser:
     * @return PictureVO
     * @author FuYongquan
     * @description 上传图片
     * @date 2025/10/12 22:09
     */
    @Override
    public PictureVO uploadPicture(MultipartFile multipartfile, PictureUploadRequest pictureUploadRequest, User loginUser) {
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NO_AUTH_ERROR);
        //用于判断是新增还是更新图片
        Long pictureId = null;
        Long spaceId = null;
        if (pictureUploadRequest != null) {
            pictureId = pictureUploadRequest.getId();
            spaceId = pictureUploadRequest.getSpaceId();
        }
        Picture oldPicture = pictureId == null ? null : this.getById(pictureId);
        // 如果是更新图片，需要验证图片是否存在
        if (pictureId != null && oldPicture == null) {
            boolean exists = this.query().eq("id", pictureId)
                    .exists();
            ThrowUtils.throwIf(!exists, ErrorCode.NOT_FOUND_ERROR, "图片不存在");
        }
        // 上传图片，得到信息
        // 按照用户id划分目录
        if (pictureId != null) {
            oldPicture = this.getById(pictureId);
            ThrowUtils.throwIf(oldPicture == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");
            Long oldSpaceId = oldPicture.getSpaceId();
            if (oldSpaceId == null) {
                boolean isOwner = ObjUtil.equal(oldPicture.getUserId(), loginUser.getId());
                if (!isAdmin(loginUser) && !isOwner) {
                    throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
                }
            } else {
                Space oldSpace = getSpaceById(oldSpaceId);
                ThrowUtils.throwIf(oldSpace == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
                ThrowUtils.throwIf(!hasSpacePermission(loginUser, oldSpaceId,
                        SpaceUserPermissionConstant.PICTURE_EDIT), ErrorCode.NO_AUTH_ERROR);
            }
            if (spaceId == null) {
                spaceId = oldSpaceId;
            } else if (!ObjUtil.equal(spaceId, oldSpaceId)) {
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "空间 id 不一致");
            }
        }
        Space space = null;
        if (spaceId != null) {
            space = getSpaceById(spaceId);
            ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
            String needPermission = pictureId == null
                    ? SpaceUserPermissionConstant.PICTURE_UPLOAD
                    : SpaceUserPermissionConstant.PICTURE_EDIT;
            ThrowUtils.throwIf(!hasSpacePermission(loginUser, spaceId, needPermission),
                    ErrorCode.NO_AUTH_ERROR);
            long currentTotalSize = Optional.ofNullable(space.getTotalSize()).orElse(0L);
            long currentTotalCount = Optional.ofNullable(space.getTotalCount()).orElse(0L);
            long oldPictureSize = oldPicture != null && spaceId.equals(oldPicture.getSpaceId())
                    ? Optional.ofNullable(oldPicture.getPicSize()).orElse(0L) : 0L;
            long newTotalSize = currentTotalSize - oldPictureSize + multipartfile.getSize();
            long newTotalCount = currentTotalCount;
            if (oldPicture == null || !spaceId.equals(oldPicture.getSpaceId())) {
                newTotalCount++;
            }
            ThrowUtils.throwIf(space.getMaxSize() != null && newTotalSize > space.getMaxSize(),
                    ErrorCode.OPERATION_ERROR, "空间容量不足");
            ThrowUtils.throwIf(space.getMaxCount() != null && newTotalCount > space.getMaxCount(),
                    ErrorCode.OPERATION_ERROR, "空间图片数量已达上限");
        }
        String uploadPathPrefix = spaceId == null
                ? String.format("public/%s", loginUser.getId())
                : String.format("space/%s", spaceId);
        UploadPictureResult uploadPictureResult = fileManager.uploadPicture(multipartfile, uploadPathPrefix);
        // 构造要入库的图片信息
        Picture picture = new Picture();
        String pictureName = uploadPictureResult.getPicName();
        if (pictureUploadRequest != null && StrUtil.isNotBlank(pictureUploadRequest.getPicName())) {
            pictureName = pictureUploadRequest.getPicName();
        }
        picture.setUrl(uploadPictureResult.getUrl());
        picture.setName(pictureName);
        picture.setPicSize(uploadPictureResult.getPicSize());
        picture.setPicWidth(uploadPictureResult.getPicWidth());
        picture.setPicHeight(uploadPictureResult.getPicHeight());
        picture.setPicScale(uploadPictureResult.getPicScale());
        picture.setPicFormat(uploadPictureResult.getPicFormat());
        picture.setPicColor(uploadPictureResult.getPicColor());
        picture.setPicColorPalette(JSONUtil.toJsonStr(uploadPictureResult.getPicColorPalette()));
        picture.setUserId(loginUser.getId());
        picture.setSpaceId(spaceId);
        picture.setPublishToPublic(resolvePublishToPublic(pictureUploadRequest, oldPicture, spaceId) ? 1 : 0);
        fillReviewParams(picture, loginUser);
        // 如果 pictureId 不为空，则更新图片信息, 否则新增图片信息
        if (pictureId != null) {
            // 如果是更新，需要补充 id 和编辑时间
            picture.setId(pictureId);
            picture.setEditTime(new Date());
        }
        boolean result = this.saveOrUpdate(picture);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR, "保存图片信息失败");
        if (oldPicture == null) {
            rewardUploadScoreIfPassed(picture);
        }
        if (space != null) {
            long oldPictureSize = oldPicture != null && spaceId.equals(oldPicture.getSpaceId())
                    ? Optional.ofNullable(oldPicture.getPicSize()).orElse(0L) : 0L;
            long totalSize = Optional.ofNullable(space.getTotalSize()).orElse(0L) - oldPictureSize
                    + Optional.ofNullable(picture.getPicSize()).orElse(0L);
            long totalCount = Optional.ofNullable(space.getTotalCount()).orElse(0L);
            if (oldPicture == null || !spaceId.equals(oldPicture.getSpaceId())) {
                totalCount++;
            }
            boolean updateSpaceResult = updateSpaceStats(spaceId, totalSize, totalCount);
            ThrowUtils.throwIf(!updateSpaceResult, ErrorCode.OPERATION_ERROR, "更新空间统计失败");
        }
        PictureVO pictureVO = getPictureVO(picture, null);
        pictureVO.setPermissionList(buildPicturePermissionList(picture, loginUser));
        return pictureVO;
    }

    @Override
    public PictureVO uploadPicture(String fileUrl, PictureUploadRequest pictureUploadRequest, User loginUser) {
        ThrowUtils.throwIf(StrUtil.isBlank(fileUrl), ErrorCode.PARAMS_ERROR, "图片地址不能为空");
        MultipartFile multipartFile = buildMultipartFileByUrl(fileUrl, 1);
        return uploadPicture(multipartFile, pictureUploadRequest, loginUser);
    }

    @Override
    public Integer uploadPictureByBatch(PictureUploadByBatchRequest pictureUploadByBatchRequest, User loginUser) {
        ThrowUtils.throwIf(pictureUploadByBatchRequest == null, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NO_AUTH_ERROR);
        String searchText = pictureUploadByBatchRequest.getSearchText();
        Integer count = pictureUploadByBatchRequest.getCount();
        ThrowUtils.throwIf(StrUtil.isBlank(searchText), ErrorCode.PARAMS_ERROR, "搜索关键词不能为空");
        if (count == null) {
            count = 10;
        }
        ThrowUtils.throwIf(count <= 0 || count > 30, ErrorCode.PARAMS_ERROR, "抓取数量超出限制");
        String namePrefix = pictureUploadByBatchRequest.getNamePrefix();
        if (StrUtil.isBlank(namePrefix)) {
            namePrefix = searchText;
        }
        String fetchUrl = String.format("https://cn.bing.com/images/async?q=%s&mmasync=1",
                URLUtil.encodeQuery(searchText, java.nio.charset.StandardCharsets.UTF_8));
        Document document;
        try {
            document = Jsoup.connect(fetchUrl).timeout(5000).get();
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "获取批量图片失败");
        }
        Element imageContainer = document.getElementsByClass("dgControl").first();
        ThrowUtils.throwIf(ObjUtil.isEmpty(imageContainer), ErrorCode.OPERATION_ERROR, "获取批量图片失败");
        Elements imageElementList = imageContainer.select("img.mimg");
        int uploadCount = 0;
        for (Element imageElement : imageElementList) {
            if (uploadCount >= count) {
                break;
            }
            String fileUrl = imageElement.attr("src");
            if (StrUtil.isBlank(fileUrl) || !fileUrl.startsWith("http")) {
                continue;
            }
            int queryIndex = fileUrl.indexOf("?");
            if (queryIndex > -1) {
                fileUrl = fileUrl.substring(0, queryIndex);
            }
            try {
                MultipartFile multipartFile = buildMultipartFileByUrl(fileUrl, uploadCount + 1);
                PictureUploadRequest pictureUploadRequest = new PictureUploadRequest();
                pictureUploadRequest.setPicName(namePrefix + (uploadCount + 1));
                this.uploadPicture(multipartFile, pictureUploadRequest, loginUser);
                uploadCount++;
            } catch (Exception ignored) {
                // 单张抓取失败时跳过，继续处理后续图片
            }
        }
        return uploadCount;
    }

    /**
     * @param pictureQueryRequest:
     * @return QueryWrapper<Picture>
     * @author FuYongquan
     * @description 将查询请求转换成 QueryWrapper对象
     * @date 2025/10/12 22:09
     */
    @Override
    public QueryWrapper<Picture> getQueryWrapper(PictureQueryRequest pictureQueryRequest) {
        QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
        if (pictureQueryRequest == null) {
            return queryWrapper;
        }
        // 从对象中取值
        Long id = pictureQueryRequest.getId();
        String name = pictureQueryRequest.getName();
        String introduction = pictureQueryRequest.getIntroduction();
        String category = pictureQueryRequest.getCategory();
        List<String> tags = pictureQueryRequest.getTags();
        Long picSize = pictureQueryRequest.getPicSize();
        Integer picWidth = pictureQueryRequest.getPicWidth();
        Integer picHeight = pictureQueryRequest.getPicHeight();
        Double picScale = pictureQueryRequest.getPicScale();
        String picFormat = pictureQueryRequest.getPicFormat();
        String picColor = pictureQueryRequest.getPicColor();
        String searchText = pictureQueryRequest.getSearchText();
        Long userId = pictureQueryRequest.getUserId();
        Integer reviewStatus = pictureQueryRequest.getReviewStatus();
        String reviewMessage = pictureQueryRequest.getReviewMessage();
        Long reviewerId = pictureQueryRequest.getReviewerId();
        Long spaceId = pictureQueryRequest.getSpaceId();
        Long searchSpaceId = pictureQueryRequest.getSearchSpaceId();
        Boolean nullSpaceId = pictureQueryRequest.getNullSpaceId();
        Boolean publishToPublic = pictureQueryRequest.getPublishToPublic();
        Boolean publicVisibleOnly = pictureQueryRequest.getPublicVisibleOnly();
        Boolean favorOnly = pictureQueryRequest.getFavorOnly();
        Long favorUserId = pictureQueryRequest.getFavorUserId();
        Date startEditTime = pictureQueryRequest.getStartEditTime();
        Date endEditTime = pictureQueryRequest.getEndEditTime();
        String sortField = pictureQueryRequest.getSortField();
        String sortOrder = pictureQueryRequest.getSortOrder();
        // 从多字段中搜索
        if (StrUtil.isNotBlank(searchText)) {
            // 需要拼接查询条件
            queryWrapper.and(qw -> qw.like("name", searchText)
                    .or()
                    .like("introduction", searchText)
            );

        }
        queryWrapper.eq(ObjUtil.isNotEmpty(id), "id", id)
                .eq(ObjUtil.isNotEmpty(userId), "userId", userId)
                .eq(ObjUtil.isNotEmpty(spaceId), "spaceId", spaceId)
                .eq(ObjUtil.isNotEmpty(searchSpaceId), "spaceId", searchSpaceId)
                .isNull(Boolean.TRUE.equals(nullSpaceId), "spaceId")
                .eq(ObjUtil.isNotEmpty(publishToPublic), "publishToPublic", Boolean.TRUE.equals(publishToPublic) ? 1 : 0)
                .like(ObjUtil.isNotEmpty(name), "name", name)
                .like(StrUtil.isNotBlank(introduction), "introduction", introduction)
                .like(StrUtil.isNotBlank(picFormat), "picFormat", picFormat)
                .like(StrUtil.isNotBlank(reviewMessage), "reviewMessage", reviewMessage)
                .eq(StrUtil.isNotBlank(category), "category", category)
                .eq(ObjUtil.isNotEmpty(picWidth), "picWidth", picWidth)
                .eq(ObjUtil.isNotEmpty(picHeight), "picHeight", picHeight)
                .eq(ObjUtil.isNotEmpty(picSize), "picSize", picSize)
                .eq(ObjUtil.isNotEmpty(picScale), "picScale", picScale)
                .eq(ObjUtil.isNotEmpty(reviewStatus), "reviewStatus", reviewStatus)
                .eq(ObjUtil.isNotEmpty(reviewerId), "reviewerId", reviewerId)
                .ge(ObjUtil.isNotEmpty(startEditTime), "editTime", startEditTime)
                .lt(ObjUtil.isNotEmpty(endEditTime), "editTime", endEditTime);
        if (StrUtil.isNotBlank(picColor)) {
            String normalizedColor = StrUtil.trim(picColor).toUpperCase();
            queryWrapper.and(colorQw -> colorQw.eq("picColor", normalizedColor)
                    .or()
                    .like("picColorPalette", "\"" + normalizedColor + "\""));
        }
        if (Boolean.TRUE.equals(favorOnly)) {
            ThrowUtils.throwIf(favorUserId == null || favorUserId <= 0, ErrorCode.PARAMS_ERROR);
            queryWrapper.inSql("id", "SELECT pictureId FROM picture_favor WHERE userId = "
                    + favorUserId + " AND isDelete = 0");
        }
        if (Boolean.TRUE.equals(publicVisibleOnly)) {
            if (spaceId != null) {
                // In space page, filter pictures that are marked to sync to public gallery.
                queryWrapper.eq("publishToPublic", 1);
            } else {
                // In public gallery, only list pictures that are actually visible to public users.
                queryWrapper.and(qw -> qw.eq("reviewStatus", PictureReviewStatusEnum.PASS.getValue())
                        .and(publicQw -> publicQw.eq("publishToPublic", 1).or().isNull("spaceId")));
            }
        }
        // JSON 数组查询
        if (CollUtil.isNotEmpty(tags)) {
            for (String tag : tags) {
                queryWrapper.like("tags", "\"" + tag + "\"");
            }
        }
        // 排序
        queryWrapper.orderBy(StrUtil.isNotBlank(sortField), "ascend".equals(sortOrder), sortField);
        return queryWrapper;
    }

    /**
     * @param picture:图片
     * @param request:请求
     * @return PictureVO
     * @author FuYongquan
     * @description 获取单个图片封装类
     * @date 2025/10/12 22:09
     */
    @Override
    public PictureVO getPictureVO(Picture picture, HttpServletRequest request) {
        // 对象转封装类
        PictureVO pictureVO = PictureVO.objToVo(picture);
        // 关联查询用户信息
        Long userId = picture.getUserId();
        if (userId != null && userId > 0) {
            User user = userFeignClient.getById(userId);
            UserVO userVO = userFeignClient.getUserVO(user);
            pictureVO.setUser(userVO);
        }
        pictureVO.setPublicVisible(isPicturePublicVisible(picture));
        List<String> permissionList = buildPicturePermissionList(picture, null);
        if (request != null) {
            try {
                User loginUser = userFeignClient.getLoginUser(request);
                permissionList = buildPicturePermissionList(picture, loginUser);
            } catch (RuntimeException ignored) {
                // 未登录时仅返回基础查看权限
            }
        }
        pictureVO.setPermissionList(permissionList);
        return pictureVO;
    }

    /**
     * @param picturePage: 图片分页对象
     * @param request: HTTP请求对象
     * @return Page<PictureVO>
     * @author FuYongquan
     * @description 返回填充了用户信息的图片视图对象分页
     * @date 2025/10/16 19:38*/
    @Override
    public Page<PictureVO> getPictureVOPage(Page<Picture> picturePage, HttpServletRequest request) {
        // 获取分页中的图片列表
        List<Picture> pictureList = picturePage.getRecords();
        // 创建视图对象分页，保持与原始分页相同的分页参数
        Page<PictureVO> pictureVOPage = new Page<>(picturePage.getCurrent(), picturePage.getSize(), picturePage.getTotal());
        // 如果图片列表为空，直接返回空的视图对象分页
        if (CollUtil.isEmpty(pictureList)) {
            return pictureVOPage;
        }
        // 对象列表 => 封装对象列表
        List<PictureVO> pictureVOList = pictureList.stream().map(PictureVO::objToVo).collect(Collectors.toList());
        User loginUser = null;
        if (request != null) {
            try {
                loginUser = userFeignClient.getLoginUser(request);
            } catch (RuntimeException ignored) {
                // 未登录时按匿名访客处理
            }
        }
        final User currentUser = loginUser;
        // 1. 关联查询用户信息
        Set<Long> userIdSet = pictureList.stream().map(Picture::getUserId).collect(Collectors.toSet());
        Map<Long, List<User>> userIdUserListMap = userFeignClient.listByIds(userIdSet).stream()
                .collect(Collectors.groupingBy(User::getId));
        // 2. 填充信息
        pictureVOList.forEach(pictureVO -> {
            Long userId = pictureVO.getUserId();
            User user = null;
            if (userIdUserListMap.containsKey(userId)) {
                user = userIdUserListMap.get(userId).get(0);
            }
            pictureVO.setUser(userFeignClient.getUserVO(user));
            Picture sourcePicture = pictureList.stream()
                    .filter(item -> ObjUtil.equal(item.getId(), pictureVO.getId()))
                    .findFirst()
                    .orElse(null);
            if (sourcePicture != null) {
                pictureVO.setPublicVisible(isPicturePublicVisible(sourcePicture));
                pictureVO.setPermissionList(buildPicturePermissionList(sourcePicture, currentUser));
            }
        });
        pictureVOPage.setRecords(pictureVOList);
        return pictureVOPage;
    }

    /**
     * @param picture: 图片实体类
     * @return void
     * @author FuYongquan
     * @description 图片数据校验
     * @date 2025/10/16 20:14
     */
    @Override
    public List<PictureVO> searchPictureByColor(Long spaceId, String picColor, User loginUser) {
        ThrowUtils.throwIf(spaceId == null || StrUtil.isBlank(picColor), ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NO_AUTH_ERROR);
        Space space = getSpaceById(spaceId);
        ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
        ThrowUtils.throwIf(!hasSpacePermission(loginUser, spaceId, SpaceUserPermissionConstant.PICTURE_EDIT),
                ErrorCode.NO_AUTH_ERROR);
        List<Picture> pictureList = this.lambdaQuery()
                .eq(Picture::getSpaceId, spaceId)
                .list();
        if (CollUtil.isEmpty(pictureList)) {
            return new ArrayList<>();
        }
        Color targetColor = Color.decode(picColor);
        return pictureList.stream()
                .filter(picture -> CollUtil.isNotEmpty(getPictureColorList(picture)))
                .sorted(Comparator.comparingDouble(picture -> {
                    double similarity = getBestColorSimilarity(targetColor, picture);
                    return -similarity;
                }))
                .limit(12)
                .map(picture -> getPictureVO(picture, null))
                .collect(Collectors.toList());
    }

    @Override
    public void editPictureByBatch(PictureEditByBatchRequest pictureEditByBatchRequest, User loginUser) {
        List<Long> pictureIdList = pictureEditByBatchRequest.getPictureIdList();
        Long spaceId = pictureEditByBatchRequest.getSpaceId();
        String category = pictureEditByBatchRequest.getCategory();
        List<String> tags = pictureEditByBatchRequest.getTags();
        ThrowUtils.throwIf(CollUtil.isEmpty(pictureIdList), ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(spaceId == null, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NO_AUTH_ERROR);
        Space space = getSpaceById(spaceId);
        ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
        ThrowUtils.throwIf(!hasSpacePermission(loginUser, spaceId, SpaceUserPermissionConstant.PICTURE_VIEW),
                ErrorCode.NO_AUTH_ERROR);
        List<Picture> pictureList = this.lambdaQuery()
                .in(Picture::getId, pictureIdList)
                .eq(Picture::getSpaceId, spaceId)
                .list();
        if (CollUtil.isEmpty(pictureList)) {
            return;
        }
        String nameRule = pictureEditByBatchRequest.getNameRule();
        long count = 1L;
        Date editTime = new Date();
        for (Picture picture : pictureList) {
            if (StrUtil.isNotBlank(category)) {
                picture.setCategory(category);
            }
            if (CollUtil.isNotEmpty(tags)) {
                picture.setTags(JSONUtil.toJsonStr(tags));
            }
            if (StrUtil.isNotBlank(nameRule)) {
                picture.setName(nameRule.replace("{序号}", String.valueOf(count++)));
            }
            picture.setEditTime(editTime);
            if (Boolean.TRUE.equals(isPublishToPublic(picture))) {
                fillReviewParams(picture, loginUser);
            }
        }
        boolean result = this.updateBatchById(pictureList);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR, "批量编辑失败");
    }

    @Override
    public CreateOutPaintingTaskResponse createPictureOutPaintingTask(
            CreatePictureOutPaintingTaskRequest createPictureOutPaintingTaskRequest, User loginUser) {
        ThrowUtils.throwIf(createPictureOutPaintingTaskRequest == null
                || createPictureOutPaintingTaskRequest.getPictureId() == null, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NO_AUTH_ERROR);
        Picture picture = this.getById(createPictureOutPaintingTaskRequest.getPictureId());
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");
        Long spaceId = picture.getSpaceId();
        if (spaceId == null) {
            boolean canEdit = isAdmin(loginUser) || ObjUtil.equal(loginUser.getId(), picture.getUserId());
            ThrowUtils.throwIf(!canEdit, ErrorCode.NO_AUTH_ERROR);
        } else {
            Space space = getSpaceById(spaceId);
            ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
            ThrowUtils.throwIf(!hasSpacePermission(loginUser, spaceId, SpaceUserPermissionConstant.PICTURE_EDIT),
                    ErrorCode.NO_AUTH_ERROR);
        }
        consumeOutPaintingScoreIfNeeded(loginUser, picture);
        CreateOutPaintingTaskRequest request = new CreateOutPaintingTaskRequest();
        CreateOutPaintingTaskRequest.Input input = new CreateOutPaintingTaskRequest.Input();
        input.setImageUrl(picture.getUrl());
        request.setInput(input);
        CreateOutPaintingTaskRequest.Parameters parameters =
                toOutPaintingParameters(createPictureOutPaintingTaskRequest.getParameters());
        if (parameters == null || !hasValidOutPaintingExtension(parameters)) {
            parameters = new CreateOutPaintingTaskRequest.Parameters();
            parameters.setTopOffset(256);
            parameters.setBottomOffset(256);
            parameters.setLeftOffset(256);
            parameters.setRightOffset(256);
        }
        request.setParameters(parameters);
        return aliYunAiApi.createOutPaintingTask(request);
    }

    @Override
    public Text2ImageTaskResponse createText2ImageTask(Text2ImageTaskRequest text2ImageTaskRequest, User loginUser) {
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NO_AUTH_ERROR);
        ThrowUtils.throwIf(text2ImageTaskRequest == null || text2ImageTaskRequest.getInput() == null
                        || StrUtil.isBlank(text2ImageTaskRequest.getInput().getPrompt()),
                ErrorCode.PARAMS_ERROR);
        consumeTextGenScoreIfNeeded(loginUser);
        if (text2ImageTaskRequest.getParameters() == null) {
            text2ImageTaskRequest.setParameters(new Text2ImageTaskRequest.Parameters());
        }
        if (StrUtil.isBlank(text2ImageTaskRequest.getModel())) {
            text2ImageTaskRequest.setModel("wanx-v1");
        }
        if (StrUtil.isBlank(text2ImageTaskRequest.getParameters().getStyle())) {
            text2ImageTaskRequest.getParameters().setStyle("<auto>");
        }
        if (StrUtil.isBlank(text2ImageTaskRequest.getParameters().getSize())) {
            text2ImageTaskRequest.getParameters().setSize("1024*1024");
        }
        Integer imageCount = text2ImageTaskRequest.getParameters().getN();
        if (imageCount == null || imageCount < 1 || imageCount > 4) {
            text2ImageTaskRequest.getParameters().setN(1);
        }
        return aliYunAiApi.createText2ImageTask(text2ImageTaskRequest);
    }

    @Override
    public PictureShareVO createPictureShare(PictureShareRequest pictureShareRequest, User loginUser) {
        ThrowUtils.throwIf(pictureShareRequest == null || pictureShareRequest.getPictureId() == null,
                ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NO_AUTH_ERROR);
        Picture picture = this.getById(pictureShareRequest.getPictureId());
        ThrowUtils.throwIf(picture == null, ErrorCode.NOT_FOUND_ERROR, "图片不存在");
        Integer expireDays = ObjUtil.defaultIfNull(pictureShareRequest.getExpireDays(), defaultShareExpireDays);
        ThrowUtils.throwIf(expireDays == null || expireDays < 1 || expireDays > MAX_SHARE_EXPIRE_DAYS,
                ErrorCode.PARAMS_ERROR, "分享有效期不合法");

        Long spaceId = picture.getSpaceId();
        if (spaceId == null) {
            ThrowUtils.throwIf(!PictureReviewStatusEnum.PASS.getValue().equals(picture.getReviewStatus()),
                    ErrorCode.OPERATION_ERROR, "待审核图片不支持分享");
        } else {
            Space space = getSpaceById(spaceId);
            ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
            ThrowUtils.throwIf(!hasSpacePermission(loginUser, spaceId, SpaceUserPermissionConstant.PICTURE_VIEW),
                    ErrorCode.NO_AUTH_ERROR);
        }

        Date expireTime = DateUtil.offsetDay(new Date(), expireDays);
        String shareCode = PictureShareUtils.generateShareCode(picture.getId(), expireTime.getTime(), pictureShareSecret);
        PictureShareVO pictureShareVO = new PictureShareVO();
        pictureShareVO.setPictureId(picture.getId());
        pictureShareVO.setShareCode(shareCode);
        pictureShareVO.setSharePath(String.format("/picture/%s?shareCode=%s", picture.getId(), shareCode));
        pictureShareVO.setExpireTime(expireTime);
        return pictureShareVO;
    }

    @Override
    public boolean verifyPictureShareCode(Picture picture, String shareCode) {
        if (picture == null || StrUtil.isBlank(shareCode)) {
            return false;
        }
        return PictureShareUtils.verifyShareCode(shareCode, picture.getId(), pictureShareSecret);
    }

    @Override
    public void doPictureReview(PictureReviewRequest pictureReviewRequest, User loginUser) {
        ThrowUtils.throwIf(pictureReviewRequest == null, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(loginUser == null || !isAdmin(loginUser), ErrorCode.NO_AUTH_ERROR);
        Long id = pictureReviewRequest.getId();
        Integer reviewStatus = pictureReviewRequest.getReviewStatus();
        PictureReviewStatusEnum reviewStatusEnum = PictureReviewStatusEnum.getEnumByValue(reviewStatus);
        ThrowUtils.throwIf(id == null || reviewStatusEnum == null
                || PictureReviewStatusEnum.REVIEWING.equals(reviewStatusEnum), ErrorCode.PARAMS_ERROR);
        Picture oldPicture = this.getById(id);
        ThrowUtils.throwIf(oldPicture == null, ErrorCode.NOT_FOUND_ERROR);
        boolean needPublicReview = oldPicture.getSpaceId() == null || isPublishToPublic(oldPicture);
        ThrowUtils.throwIf(!needPublicReview, ErrorCode.OPERATION_ERROR, "该图片未同步公共图库，无需审核");
        ThrowUtils.throwIf(reviewStatus.equals(oldPicture.getReviewStatus()), ErrorCode.PARAMS_ERROR, "请勿重复审核");
        Picture updatePicture = new Picture();
        updatePicture.setId(id);
        updatePicture.setReviewStatus(reviewStatus);
        updatePicture.setReviewMessage(pictureReviewRequest.getReviewMessage());
        updatePicture.setReviewerId(loginUser.getId());
        updatePicture.setReviewTime(new Date());
        boolean result = this.updateById(updatePicture);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        if (PictureReviewStatusEnum.PASS.getValue().equals(reviewStatus)
                && !PictureReviewStatusEnum.PASS.getValue().equals(oldPicture.getReviewStatus())) {
            Picture rewardPicture = this.getById(id);
            rewardUploadScoreIfPassed(rewardPicture);
        }
        userMessageManager.sendReviewNotification(oldPicture, reviewStatus,
                pictureReviewRequest.getReviewMessage(), loginUser.getId());
    }

    @Override
    public void fillReviewParams(Picture picture, User loginUser) {
        ThrowUtils.throwIf(picture == null, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NO_AUTH_ERROR);
        boolean needPublicReview = picture.getSpaceId() == null || Boolean.TRUE.equals(isPublishToPublic(picture));
        if (!needPublicReview) {
            picture.setReviewStatus(PictureReviewStatusEnum.PASS.getValue());
            picture.setReviewMessage("空间内图片无需审核");
            picture.setReviewerId(null);
            picture.setReviewTime(null);
            return;
        }
        if (isAdmin(loginUser)) {
            picture.setReviewStatus(PictureReviewStatusEnum.PASS.getValue());
            picture.setReviewerId(loginUser.getId());
            picture.setReviewMessage("管理员操作自动通过审核");
            picture.setReviewTime(new Date());
            return;
        }
        picture.setReviewStatus(PictureReviewStatusEnum.REVIEWING.getValue());
        picture.setReviewMessage("已提交公共图库审核");
        picture.setReviewerId(null);
        picture.setReviewTime(null);
    }

    private void rewardUploadScoreIfPassed(Picture picture) {
        if (picture == null || picture.getId() == null || picture.getUserId() == null) {
            return;
        }
        if (!PictureReviewStatusEnum.PASS.getValue().equals(picture.getReviewStatus())) {
            return;
        }
        UserScoreChangeRequest scoreChangeRequest = new UserScoreChangeRequest();
        scoreChangeRequest.setUserId(picture.getUserId());
        scoreChangeRequest.setScoreChange(ScoreConstant.UPLOAD_REWARD_SCORE);
        scoreChangeRequest.setBizType(ScoreConstant.BIZ_TYPE_UPLOAD_PASS_REWARD);
        scoreChangeRequest.setBizKey(String.valueOf(picture.getId()));
        scoreChangeRequest.setDescription("上传图片审核通过奖励");
        scoreChangeRequest.setDailyLimit(ScoreConstant.DAILY_REWARD_LIMIT);
        scoreChangeRequest.setRejectDuplicateBizKey(true);
        userFeignClient.changeScore(scoreChangeRequest);
    }

    private void consumeOutPaintingScoreIfNeeded(User loginUser, Picture picture) {
        if (loginUser == null || loginUser.getId() == null || picture == null || picture.getId() == null) {
            return;
        }
        User latestUser = userFeignClient.getById(loginUser.getId());
        if (isVipActive(latestUser)) {
            return;
        }
        UserScoreChangeRequest scoreChangeRequest = new UserScoreChangeRequest();
        scoreChangeRequest.setUserId(loginUser.getId());
        scoreChangeRequest.setScoreChange(-ScoreConstant.AI_OUT_PAINTING_COST_SCORE);
        scoreChangeRequest.setBizType(ScoreConstant.BIZ_TYPE_AI_OUT_PAINTING_COST);
        scoreChangeRequest.setBizKey(picture.getId() + ":" + System.currentTimeMillis());
        scoreChangeRequest.setDescription("AI扩图积分扣减");
        scoreChangeRequest.setCheckScoreEnough(true);
        Boolean changed = userFeignClient.changeScore(scoreChangeRequest);
        ThrowUtils.throwIf(!Boolean.TRUE.equals(changed), ErrorCode.OPERATION_ERROR, "AI扩图积分扣减失败，请稍后重试");
    }

    private void consumeTextGenScoreIfNeeded(User loginUser) {
        if (loginUser == null || loginUser.getId() == null) {
            return;
        }
        User latestUser = userFeignClient.getById(loginUser.getId());
        if (isVipActive(latestUser)) {
            return;
        }
        UserScoreChangeRequest scoreChangeRequest = new UserScoreChangeRequest();
        scoreChangeRequest.setUserId(loginUser.getId());
        scoreChangeRequest.setScoreChange(-ScoreConstant.AI_TEXT_GEN_COST_SCORE);
        scoreChangeRequest.setBizType(ScoreConstant.BIZ_TYPE_AI_TEXT_GEN_COST);
        scoreChangeRequest.setBizKey(loginUser.getId() + ":" + System.currentTimeMillis());
        scoreChangeRequest.setDescription("AI生图积分扣减");
        scoreChangeRequest.setCheckScoreEnough(true);
        Boolean changed = userFeignClient.changeScore(scoreChangeRequest);
        ThrowUtils.throwIf(!Boolean.TRUE.equals(changed), ErrorCode.OPERATION_ERROR, "AI生图积分扣减失败，请稍后重试");
    }

    private boolean isVipActive(User user) {
        if (user == null || user.getId() == null) {
            return false;
        }
        if (UserConstant.ADMIN_ROLE.equals(user.getUserRole())) {
            return true;
        }
        if (!UserConstant.VIP_ROLE.equals(user.getUserRole())) {
            return false;
        }
        return user.getVipExpireTime() != null && user.getVipExpireTime().after(new Date());
    }

    private CreateOutPaintingTaskRequest.Parameters toOutPaintingParameters(
            CreatePictureOutPaintingTaskRequest.Parameters source) {
        if (source == null) {
            return null;
        }
        CreateOutPaintingTaskRequest.Parameters target = new CreateOutPaintingTaskRequest.Parameters();
        target.setAngle(source.getAngle());
        target.setOutputRatio(source.getOutputRatio());
        target.setXScale(source.getXScale());
        target.setYScale(source.getYScale());
        target.setTopOffset(source.getTopOffset());
        target.setBottomOffset(source.getBottomOffset());
        target.setLeftOffset(source.getLeftOffset());
        target.setRightOffset(source.getRightOffset());
        target.setBestQuality(source.getBestQuality());
        target.setLimitImageSize(source.getLimitImageSize());
        target.setAddWatermark(source.getAddWatermark());
        return target;
    }

    private boolean hasValidOutPaintingExtension(CreateOutPaintingTaskRequest.Parameters parameters) {
        if (parameters == null) {
            return false;
        }
        boolean hasValidScale = (parameters.getXScale() != null && parameters.getXScale() > 1.0F)
                || (parameters.getYScale() != null && parameters.getYScale() > 1.0F);
        boolean hasValidOffset = (parameters.getTopOffset() != null && parameters.getTopOffset() > 0)
                || (parameters.getBottomOffset() != null && parameters.getBottomOffset() > 0)
                || (parameters.getLeftOffset() != null && parameters.getLeftOffset() > 0)
                || (parameters.getRightOffset() != null && parameters.getRightOffset() > 0);
        return hasValidScale || hasValidOffset;
    }

    private double getBestColorSimilarity(Color targetColor, Picture picture) {
        return getPictureColorList(picture).stream()
                .map(this::safeDecodeColor)
                .filter(ObjUtil::isNotNull)
                .mapToDouble(color -> ColorSimilarUtils.calculateSimilarity(targetColor, color))
                .max()
                .orElse(Double.MIN_VALUE);
    }

    private List<String> getPictureColorList(Picture picture) {
        if (picture == null) {
            return List.of();
        }
        String picColorPalette = picture.getPicColorPalette();
        if (JSONUtil.isTypeJSONArray(picColorPalette)) {
            List<String> colorList = JSONUtil.toList(picColorPalette, String.class);
            if (CollUtil.isNotEmpty(colorList)) {
                return colorList;
            }
        }
        if (StrUtil.isNotBlank(picture.getPicColor())) {
            return List.of(picture.getPicColor());
        }
        return List.of();
    }

    private Color safeDecodeColor(String hexColor) {
        if (StrUtil.isBlank(hexColor)) {
            return null;
        }
        try {
            return Color.decode(hexColor);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private List<String> buildPicturePermissionList(Picture picture, User loginUser) {
        List<String> permissionList = new ArrayList<>();
        permissionList.add(SpaceUserPermissionConstant.PICTURE_VIEW);
        if (picture == null || loginUser == null) {
            return permissionList;
        }
        Long spaceId = picture.getSpaceId();
        if (spaceId == null) {
            boolean isOwner = ObjUtil.equal(loginUser.getId(), picture.getUserId());
            if (isAdmin(loginUser) || isOwner) {
                permissionList.add(SpaceUserPermissionConstant.PICTURE_EDIT);
                permissionList.add(SpaceUserPermissionConstant.PICTURE_DELETE);
            }
            return permissionList;
        }
        Space space = getSpaceById(spaceId);
        if (space == null) {
            return permissionList;
        }
        return getSpacePermissionList(loginUser, spaceId);
    }

    private boolean isAdmin(User loginUser) {
        return loginUser != null && UserConstant.ADMIN_ROLE.equals(loginUser.getUserRole());
    }

    private boolean isPublishToPublic(Picture picture) {
        return picture != null && picture.getPublishToPublic() != null && picture.getPublishToPublic() == 1;
    }

    private boolean isPicturePublicVisible(Picture picture) {
        if (picture == null || picture.getReviewStatus() == null) {
            return false;
        }
        if (picture.getSpaceId() == null) {
            return PictureReviewStatusEnum.PASS.getValue().equals(picture.getReviewStatus());
        }
        return isPublishToPublic(picture)
                && PictureReviewStatusEnum.PASS.getValue().equals(picture.getReviewStatus());
    }

    private boolean resolvePublishToPublic(PictureUploadRequest pictureUploadRequest, Picture oldPicture, Long spaceId) {
        if (pictureUploadRequest != null && pictureUploadRequest.getPublishToPublic() != null) {
            return pictureUploadRequest.getPublishToPublic();
        }
        if (oldPicture != null && oldPicture.getPublishToPublic() != null) {
            return oldPicture.getPublishToPublic() == 1;
        }
        return spaceId == null;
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

    private List<String> getSpacePermissionList(User loginUser, Long spaceId) {
        SpacePermissionListRequest request = new SpacePermissionListRequest();
        request.setUserId(loginUser.getId());
        request.setUserRole(loginUser.getUserRole());
        request.setSpaceId(spaceId);
        List<String> permissionList = spaceFeignClient.getPermissionList(request);
        return CollUtil.isEmpty(permissionList) ? List.of(SpaceUserPermissionConstant.PICTURE_VIEW) : permissionList;
    }

    private boolean updateSpaceStats(Long spaceId, Long totalSize, Long totalCount) {
        SpaceStatsUpdateRequest request = new SpaceStatsUpdateRequest();
        request.setSpaceId(spaceId);
        request.setTotalSize(totalSize);
        request.setTotalCount(totalCount);
        return Boolean.TRUE.equals(spaceFeignClient.updateStats(request));
    }

    private MultipartFile buildMultipartFileByUrl(String fileUrl, int index) {
        byte[] bytes = HttpUtil.downloadBytes(fileUrl);
        ThrowUtils.throwIf(bytes == null || bytes.length == 0, ErrorCode.OPERATION_ERROR, "下载图片失败");
        String path = URLUtil.url(fileUrl).getPath();
        String filename = FileUtil.getName(path);
        if (StrUtil.isBlank(filename)) {
            filename = "batch_" + index + ".jpg";
        }
        if (StrUtil.isBlank(FileUtil.getSuffix(filename))) {
            filename = filename + ".jpg";
        }
        return new ByteArrayMultipartFile(filename, filename, null, bytes);
    }

    @Override
    public void validPicture(Picture picture) {
        ThrowUtils.throwIf(picture == null, ErrorCode.PARAMS_ERROR, "上传文件不能为空");
        // 从对象中取值
        Long id = picture.getId();
        String url = picture.getUrl();
        String introduction = picture.getIntroduction();
        // 修改数据时，id 不能为空，有参数则校验
        ThrowUtils.throwIf(id == null && picture.getUserId() != null, ErrorCode.PARAMS_ERROR, "图片id不能为空");
        if(StrUtil.isNotBlank(url)){
            ThrowUtils.throwIf(url.length() > 1024, ErrorCode.PARAMS_ERROR, "图片url不能超过1024个字符");
        }
        if(StrUtil.isNotBlank(introduction)){
            ThrowUtils.throwIf(introduction.length() > 1024, ErrorCode.PARAMS_ERROR, "图片简介不能超过1024个字符");
        }
        // 剩下可以自行再添加
    }
}
