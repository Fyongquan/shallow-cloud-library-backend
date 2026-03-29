package com.fyq.shallowcloudlibrarybackend.service.impl;

import cn.hutool.core.util.NumberUtil;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.constant.UserConstant;
import com.fyq.shallowcloudlibrarybackend.exception.ThrowUtils;
import com.fyq.shallowcloudlibrarybackend.mapper.SpaceMapper;
import com.fyq.shallowcloudlibrarybackend.model.dto.space.analyze.SpaceAnalyzeRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.space.analyze.SpaceCategoryAnalyzeRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.space.analyze.SpaceRankAnalyzeRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.space.analyze.SpaceSizeAnalyzeRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.space.analyze.SpaceTagAnalyzeRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.space.analyze.SpaceUsageAnalyzeRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.space.analyze.SpaceUserAnalyzeRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.Space;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.vo.space.analyze.SpaceCategoryAnalyzeResponse;
import com.fyq.shallowcloudlibrarybackend.model.vo.space.analyze.SpaceSizeAnalyzeResponse;
import com.fyq.shallowcloudlibrarybackend.model.vo.space.analyze.SpaceTagAnalyzeResponse;
import com.fyq.shallowcloudlibrarybackend.model.vo.space.analyze.SpaceUsageAnalyzeResponse;
import com.fyq.shallowcloudlibrarybackend.model.vo.space.analyze.SpaceUserAnalyzeResponse;
import com.fyq.shallowcloudlibrarybackend.service.SpaceAnalyzeService;
import com.fyq.shallowcloudlibrarybackend.service.SpaceService;
import org.fyq.shallowcloudlibrarybackendserviceclient.service.PictureFeignClient;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 空间分析服务实现
 */
@Service
public class SpaceAnalyzeServiceImpl extends ServiceImpl<SpaceMapper, Space> implements SpaceAnalyzeService {

    private final SpaceService spaceService;
    private final PictureFeignClient pictureFeignClient;

    public SpaceAnalyzeServiceImpl(SpaceService spaceService, PictureFeignClient pictureFeignClient) {
        this.spaceService = spaceService;
        this.pictureFeignClient = pictureFeignClient;
    }

    @Override
    public SpaceUsageAnalyzeResponse getSpaceUsageAnalyze(SpaceUsageAnalyzeRequest request, User loginUser) {
        ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR);
        if (request.isQueryAll() || request.isQueryPublic()) {
            checkSpaceAnalyzeAuth(request, loginUser);
            List<Object> pictureObjList = pictureFeignClient.getPictureObjList(request);
            long usedSize = pictureObjList.stream()
                    .mapToLong(this::safeObjectToLong)
                    .sum();
            long usedCount = pictureObjList.size();
            SpaceUsageAnalyzeResponse response = new SpaceUsageAnalyzeResponse();
            response.setUsedSize(usedSize);
            response.setUsedCount(usedCount);
            return response;
        }

        Long spaceId = request.getSpaceId();
        ThrowUtils.throwIf(spaceId == null || spaceId <= 0, ErrorCode.PARAMS_ERROR);
        Space space = spaceService.getById(spaceId);
        ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
        checkSpaceAnalyzeAuth(request, loginUser);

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
        return pictureFeignClient.getSpaceCategoryAnalyze(request);
    }

    @Override
    public List<SpaceTagAnalyzeResponse> getSpaceTagAnalyze(SpaceTagAnalyzeRequest request, User loginUser) {
        ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR);
        checkSpaceAnalyzeAuth(request, loginUser);
        List<String> tagsJsonList = pictureFeignClient.getTagsJson(request);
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
        List<Long> picSizeList = pictureFeignClient.getPicSizeList(request);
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
        return pictureFeignClient.querySpaceUserAnalyze(request).stream()
                .map(result -> new SpaceUserAnalyzeResponse(
                        String.valueOf(result.get("period")),
                        safeObjectToLong(result.get("count"))))
                .collect(Collectors.toList());
    }

    @Override
    public List<Space> getSpaceRankAnalyze(SpaceRankAnalyzeRequest request, User loginUser) {
        ThrowUtils.throwIf(request == null, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(!isAdmin(loginUser), ErrorCode.NO_AUTH_ERROR);
        int topN = request.getTopN() == null ? 10 : request.getTopN();
        ThrowUtils.throwIf(topN <= 0 || topN > 50, ErrorCode.PARAMS_ERROR, "排行数量超出限制");
        if (request.isQueryPublic()) {
            return List.of();
        }
        QueryWrapper<Space> queryWrapper = new QueryWrapper<>();
        if (!request.isQueryAll() && request.getSpaceId() != null && request.getSpaceId() > 0) {
            queryWrapper.eq("id", request.getSpaceId());
        }
        queryWrapper.select("id", "spaceName", "userId", "totalSize", "totalCount", "maxSize", "maxCount")
                .orderByDesc("totalSize")
                .last("limit " + topN);
        return spaceService.list(queryWrapper);
    }

    private void checkSpaceAnalyzeAuth(SpaceAnalyzeRequest request, User loginUser) {
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR);
        if (request.isQueryAll() || request.isQueryPublic()) {
            ThrowUtils.throwIf(!isAdmin(loginUser), ErrorCode.NO_AUTH_ERROR);
            return;
        }
        Long spaceId = request.getSpaceId();
        ThrowUtils.throwIf(spaceId == null || spaceId <= 0, ErrorCode.PARAMS_ERROR, "未指定分析空间");
        Space space = spaceService.getById(spaceId);
        ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
        spaceService.checkSpaceAuth(loginUser, space);
    }

    private long safeLong(Long value) {
        return value == null ? 0L : value;
    }

    private long safeObjectToLong(Object value) {
        if (value == null) {
            return 0L;
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        String text = String.valueOf(value).trim();
        if (text.isEmpty()) {
            return 0L;
        }
        return NumberUtil.parseNumber(text).longValue();
    }

    private boolean isAdmin(User loginUser) {
        return loginUser != null && UserConstant.ADMIN_ROLE.equals(loginUser.getUserRole());
    }
}
