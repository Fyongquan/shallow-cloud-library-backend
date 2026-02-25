package com.fyq.shallowcloudlibrarybackend.service.impl;

import cn.hutool.core.util.NumberUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.exception.BusinessException;
import com.fyq.shallowcloudlibrarybackend.exception.ThrowUtils;
import com.fyq.shallowcloudlibrarybackend.mapper.SpaceMapper;
import com.fyq.shallowcloudlibrarybackend.model.dto.space.analyze.SpaceAnalyzeRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.space.analyze.SpaceCategoryAnalyzeRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.space.analyze.SpaceRankAnalyzeRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.space.analyze.SpaceSizeAnalyzeRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.space.analyze.SpaceTagAnalyzeRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.space.analyze.SpaceUsageAnalyzeRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.space.analyze.SpaceUserAnalyzeRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.Picture;
import com.fyq.shallowcloudlibrarybackend.model.entity.Space;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.vo.space.analyze.SpaceCategoryAnalyzeResponse;
import com.fyq.shallowcloudlibrarybackend.model.vo.space.analyze.SpaceSizeAnalyzeResponse;
import com.fyq.shallowcloudlibrarybackend.model.vo.space.analyze.SpaceTagAnalyzeResponse;
import com.fyq.shallowcloudlibrarybackend.model.vo.space.analyze.SpaceUsageAnalyzeResponse;
import com.fyq.shallowcloudlibrarybackend.model.vo.space.analyze.SpaceUserAnalyzeResponse;
import com.fyq.shallowcloudlibrarybackend.service.PictureService;
import com.fyq.shallowcloudlibrarybackend.service.SpaceAnalyzeService;
import com.fyq.shallowcloudlibrarybackend.service.SpaceService;
import com.fyq.shallowcloudlibrarybackend.service.UserService;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/**
 * 空间分析服务实现
 */
@Service
public class SpaceAnalyzeServiceImpl extends ServiceImpl<SpaceMapper, Space> implements SpaceAnalyzeService {

    private final UserService userService;
    private final SpaceService spaceService;
    private final PictureService pictureService;

    public SpaceAnalyzeServiceImpl(UserService userService, SpaceService spaceService, PictureService pictureService) {
        this.userService = userService;
        this.spaceService = spaceService;
        this.pictureService = pictureService;
    }

    @Override
    public SpaceUsageAnalyzeResponse getSpaceUsageAnalyze(SpaceUsageAnalyzeRequest spaceUsageAnalyzeRequest,
                                                          User loginUser) {
        ThrowUtils.throwIf(spaceUsageAnalyzeRequest == null, ErrorCode.PARAMS_ERROR);
        if (spaceUsageAnalyzeRequest.isQueryAll() || spaceUsageAnalyzeRequest.isQueryPublic()) {
            checkSpaceAnalyzeAuth(spaceUsageAnalyzeRequest, loginUser);
            QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
            queryWrapper.select("picSize");
            fillAnalyzeQueryWrapper(spaceUsageAnalyzeRequest, queryWrapper);
            List<Object> pictureObjList = pictureService.getBaseMapper().selectObjs(queryWrapper);
            long usedSize = pictureObjList.stream()
                    .filter(ObjUtil::isNotNull)
                    .mapToLong(obj -> ((Number) obj).longValue())
                    .sum();
            long usedCount = pictureObjList.size();
            SpaceUsageAnalyzeResponse response = new SpaceUsageAnalyzeResponse();
            response.setUsedSize(usedSize);
            response.setUsedCount(usedCount);
            return response;
        }

        Long spaceId = spaceUsageAnalyzeRequest.getSpaceId();
        ThrowUtils.throwIf(spaceId == null || spaceId <= 0, ErrorCode.PARAMS_ERROR);
        Space space = spaceService.getById(spaceId);
        ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
        checkSpaceAnalyzeAuth(spaceUsageAnalyzeRequest, loginUser);
        long totalSize = safeLong(space.getTotalSize());
        long totalCount = safeLong(space.getTotalCount());
        Long maxSize = space.getMaxSize();
        Long maxCount = space.getMaxCount();
        SpaceUsageAnalyzeResponse response = new SpaceUsageAnalyzeResponse();
        response.setUsedSize(totalSize);
        response.setUsedCount(totalCount);
        response.setMaxSize(maxSize);
        response.setMaxCount(maxCount);
        if (maxSize != null && maxSize > 0) {
            response.setSizeUsageRatio(NumberUtil.round(totalSize * 100.0 / maxSize, 2).doubleValue());
        }
        if (maxCount != null && maxCount > 0) {
            response.setCountUsageRatio(NumberUtil.round(totalCount * 100.0 / maxCount, 2).doubleValue());
        }
        return response;
    }

    @Override
    public List<SpaceCategoryAnalyzeResponse> getSpaceCategoryAnalyze(SpaceCategoryAnalyzeRequest request,
                                                                      User loginUser) {
        ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR);
        checkSpaceAnalyzeAuth(request, loginUser);
        QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
        fillAnalyzeQueryWrapper(request, queryWrapper);
        queryWrapper.select("category", "count(*) as count", "sum(picSize) as totalSize")
                .groupBy("category");
        return pictureService.getBaseMapper().selectMaps(queryWrapper).stream()
                .map(result -> new SpaceCategoryAnalyzeResponse(
                        StrUtil.blankToDefault((String) result.get("category"), "未分类"),
                        ((Number) result.get("count")).longValue(),
                        result.get("totalSize") == null ? 0L : ((Number) result.get("totalSize")).longValue()))
                .collect(Collectors.toList());
    }

    @Override
    public List<SpaceTagAnalyzeResponse> getSpaceTagAnalyze(SpaceTagAnalyzeRequest request, User loginUser) {
        ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR);
        checkSpaceAnalyzeAuth(request, loginUser);
        QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
        fillAnalyzeQueryWrapper(request, queryWrapper);
        queryWrapper.select("tags");
        List<String> tagsJsonList = pictureService.getBaseMapper().selectObjs(queryWrapper).stream()
                .filter(ObjUtil::isNotNull)
                .map(Object::toString)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.toList());
        Map<String, Long> tagCountMap = tagsJsonList.stream()
                .flatMap(tagsJson -> JSONUtil.toList(tagsJson, String.class).stream())
                .collect(Collectors.groupingBy(tag -> tag, Collectors.counting()));
        return tagCountMap.entrySet().stream()
                .sorted((a, b) -> Long.compare(b.getValue(), a.getValue()))
                .map(entry -> new SpaceTagAnalyzeResponse(entry.getKey(), entry.getValue()))
                .collect(Collectors.toList());
    }

    @Override
    public List<SpaceSizeAnalyzeResponse> getSpaceSizeAnalyze(SpaceSizeAnalyzeRequest request, User loginUser) {
        ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR);
        checkSpaceAnalyzeAuth(request, loginUser);
        QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
        fillAnalyzeQueryWrapper(request, queryWrapper);
        queryWrapper.select("picSize");
        List<Long> picSizeList = pictureService.getBaseMapper().selectObjs(queryWrapper).stream()
                .filter(ObjUtil::isNotNull)
                .map(size -> ((Number) size).longValue())
                .collect(Collectors.toList());
        Map<String, Long> sizeRanges = new LinkedHashMap<>();
        sizeRanges.put("<100KB", picSizeList.stream().filter(size -> size < 100 * 1024).count());
        sizeRanges.put("100KB-500KB", picSizeList.stream().filter(size -> size >= 100 * 1024 && size < 500 * 1024).count());
        sizeRanges.put("500KB-1MB", picSizeList.stream().filter(size -> size >= 500 * 1024 && size < 1024 * 1024).count());
        sizeRanges.put(">1MB", picSizeList.stream().filter(size -> size >= 1024 * 1024).count());
        return sizeRanges.entrySet().stream()
                .map(entry -> new SpaceSizeAnalyzeResponse(entry.getKey(), entry.getValue()))
                .collect(Collectors.toList());
    }

    @Override
    public List<SpaceUserAnalyzeResponse> getSpaceUserAnalyze(SpaceUserAnalyzeRequest request, User loginUser) {
        ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR);
        checkSpaceAnalyzeAuth(request, loginUser);
        QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
        fillAnalyzeQueryWrapper(request, queryWrapper);
        queryWrapper.eq(ObjUtil.isNotNull(request.getUserId()), "userId", request.getUserId());
        String timeDimension = StrUtil.blankToDefault(request.getTimeDimension(), "day");
        switch (timeDimension) {
            case "day":
                queryWrapper.select("DATE_FORMAT(createTime, '%Y-%m-%d') as period", "count(*) as count");
                break;
            case "week":
                queryWrapper.select("YEARWEEK(createTime) as period", "count(*) as count");
                break;
            case "month":
                queryWrapper.select("DATE_FORMAT(createTime, '%Y-%m') as period", "count(*) as count");
                break;
            default:
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "不支持的时间维度");
        }
        queryWrapper.groupBy("period").orderByAsc("period");
        return pictureService.getBaseMapper().selectMaps(queryWrapper).stream()
                .map(result -> new SpaceUserAnalyzeResponse(
                        String.valueOf(result.get("period")),
                        ((Number) result.get("count")).longValue()))
                .collect(Collectors.toList());
    }

    @Override
    public List<Space> getSpaceRankAnalyze(SpaceRankAnalyzeRequest request, User loginUser) {
        ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(loginUser == null || !userService.isAdmin(loginUser), ErrorCode.NO_AUTH_ERROR);
        int topN = request.getTopN() == null ? 10 : request.getTopN();
        ThrowUtils.throwIf(topN <= 0 || topN > 50, ErrorCode.PARAMS_ERROR, "排行数量超出限制");
        QueryWrapper<Space> queryWrapper = new QueryWrapper<>();
        queryWrapper.select("id", "spaceName", "userId", "totalSize", "totalCount", "maxSize", "maxCount")
                .orderByDesc("totalSize")
                .last("limit " + topN);
        return spaceService.list(queryWrapper);
    }

    private void checkSpaceAnalyzeAuth(SpaceAnalyzeRequest request, User loginUser) {
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR);
        if (request.isQueryAll() || request.isQueryPublic()) {
            ThrowUtils.throwIf(!userService.isAdmin(loginUser), ErrorCode.NO_AUTH_ERROR);
            return;
        }
        Long spaceId = request.getSpaceId();
        ThrowUtils.throwIf(spaceId == null || spaceId <= 0, ErrorCode.PARAMS_ERROR, "未指定分析空间");
        Space space = spaceService.getById(spaceId);
        ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
        spaceService.checkSpaceAuth(loginUser, space);
    }

    private void fillAnalyzeQueryWrapper(SpaceAnalyzeRequest request, QueryWrapper<Picture> queryWrapper) {
        if (request.isQueryAll()) {
            return;
        }
        if (request.isQueryPublic()) {
            queryWrapper.isNull("spaceId");
            return;
        }
        Long spaceId = request.getSpaceId();
        if (spaceId != null) {
            queryWrapper.eq("spaceId", spaceId);
            return;
        }
        throw new BusinessException(ErrorCode.PARAMS_ERROR, "未指定查询范围");
    }

    private long safeLong(Long value) {
        return value == null ? 0L : value;
    }
}
