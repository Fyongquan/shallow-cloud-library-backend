package org.fyq.shallowcloudlibrarybackendpictureservice.controller;

import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.exception.ThrowUtils;
import com.fyq.shallowcloudlibrarybackend.model.dto.dashboard.PlatformOverviewRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.space.analyze.SpaceAnalyzeRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.space.analyze.SpaceCategoryAnalyzeRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.space.analyze.SpaceSizeAnalyzeRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.space.analyze.SpaceTagAnalyzeRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.space.analyze.SpaceUsageAnalyzeRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.space.analyze.SpaceUserAnalyzeRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.Picture;
import com.fyq.shallowcloudlibrarybackend.model.vo.dashboard.PlatformOverviewDailyStatVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.dashboard.PlatformPictureStatsVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.space.analyze.SpaceCategoryAnalyzeResponse;
import com.fyq.shallowcloudlibrarybackend.service.PictureService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/picture/inner")
public class PictureInnerController {

    private final PictureService pictureService;

    public PictureInnerController(PictureService pictureService) {
        this.pictureService = pictureService;
    }

    @GetMapping("/get/id")
    public Picture getById(@RequestParam("pictureId") Long pictureId) {
        ThrowUtils.throwIf(pictureId == null || pictureId <= 0, ErrorCode.PARAMS_ERROR);
        return pictureService.getById(pictureId);
    }

    @PostMapping("/analyze/picture_obj")
    public List<Object> getPictureObjList(@RequestBody SpaceUsageAnalyzeRequest request) {
        QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
        queryWrapper.select("picSize");
        fillAnalyzeQueryWrapper(request, queryWrapper);
        return pictureService.getBaseMapper().selectObjs(queryWrapper);
    }

    @PostMapping("/analyze/space_category")
    public List<SpaceCategoryAnalyzeResponse> getSpaceCategoryAnalyze(@RequestBody SpaceCategoryAnalyzeRequest request) {
        QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
        fillAnalyzeQueryWrapper(request, queryWrapper);
        queryWrapper.select("category", "count(*) as count", "sum(picSize) as totalSize")
                .groupBy("category");
        return pictureService.getBaseMapper().selectMaps(queryWrapper).stream()
                .map(result -> new SpaceCategoryAnalyzeResponse(
                        StrUtil.blankToDefault((String) result.get("category"), "Uncategorized"),
                        ((Number) result.get("count")).longValue(),
                        result.get("totalSize") == null ? 0L : ((Number) result.get("totalSize")).longValue()))
                .collect(Collectors.toList());
    }

    @PostMapping("/analyze/tag_json")
    public List<String> getTagsJson(@RequestBody SpaceTagAnalyzeRequest request) {
        QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
        fillAnalyzeQueryWrapper(request, queryWrapper);
        queryWrapper.select("tags");
        return pictureService.getBaseMapper().selectObjs(queryWrapper).stream()
                .filter(ObjUtil::isNotNull)
                .map(Object::toString)
                .filter(StrUtil::isNotBlank)
                .collect(Collectors.toList());
    }

    @PostMapping("/analyze/picture_size")
    public List<Long> getPicSizeList(@RequestBody SpaceSizeAnalyzeRequest request) {
        QueryWrapper<Picture> queryWrapper = new QueryWrapper<>();
        fillAnalyzeQueryWrapper(request, queryWrapper);
        queryWrapper.select("picSize");
        return pictureService.getBaseMapper().selectObjs(queryWrapper).stream()
                .filter(ObjUtil::isNotNull)
                .map(size -> ((Number) size).longValue())
                .collect(Collectors.toList());
    }

    @PostMapping("/analyze/query_space_user")
    public List<Map<String, Object>> querySpaceUserAnalyze(@RequestBody SpaceUserAnalyzeRequest request) {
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
                throw new IllegalArgumentException("\u4e0d\u652f\u6301\u7684\u65f6\u95f4\u7ef4\u5ea6");
        }
        queryWrapper.groupBy("period").orderByAsc("period");
        return pictureService.getBaseMapper().selectMaps(queryWrapper);
    }

    @PostMapping("/stats/platform")
    public PlatformPictureStatsVO getPlatformPictureStats(@RequestBody(required = false) PlatformOverviewRequest request) {
        int days = normalizeDays(request == null ? null : request.getDays());
        LocalDate today = LocalDate.now();
        LocalDate startDate = today.minusDays(days - 1L);
        LocalDateTime startTime = startDate.atStartOfDay();
        LocalDateTime endTimeExclusive = today.plusDays(1L).atStartOfDay();

        long totalPictureCount = pictureService.lambdaQuery().count();
        long recentUploadCount = pictureService.lambdaQuery()
                .ge(Picture::getCreateTime, startTime)
                .lt(Picture::getCreateTime, endTimeExclusive)
                .count();

        QueryWrapper<Picture> activeUserWrapper = new QueryWrapper<>();
        activeUserWrapper.select("count(distinct userId) as activeUserCount")
                .ge("createTime", startTime)
                .lt("createTime", endTimeExclusive);
        Map<String, Object> activeUserMap = pictureService.getBaseMapper().selectMaps(activeUserWrapper).stream()
                .findFirst()
                .orElse(null);
        long recentActiveUserCount = activeUserMap == null || activeUserMap.get("activeUserCount") == null
                ? 0L
                : ((Number) activeUserMap.get("activeUserCount")).longValue();

        QueryWrapper<Picture> dailyWrapper = new QueryWrapper<>();
        dailyWrapper.select(
                        "DATE_FORMAT(createTime, '%Y-%m-%d') as day",
                        "count(*) as uploadCount",
                        "count(distinct userId) as activeUserCount"
                )
                .ge("createTime", startTime)
                .lt("createTime", endTimeExclusive)
                .groupBy("day")
                .orderByAsc("day");
        List<Map<String, Object>> rawDailyList = pictureService.getBaseMapper().selectMaps(dailyWrapper);
        Map<String, Map<String, Object>> rawDailyMap = rawDailyList.stream()
                .filter(item -> item.get("day") != null)
                .collect(Collectors.toMap(item -> String.valueOf(item.get("day")), item -> item));

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
        List<PlatformOverviewDailyStatVO> dailyStats = new ArrayList<>();
        for (int i = 0; i < days; i++) {
            String day = startDate.plusDays(i).format(formatter);
            Map<String, Object> currentDayData = rawDailyMap.get(day);
            PlatformOverviewDailyStatVO item = new PlatformOverviewDailyStatVO();
            item.setDay(day);
            item.setUploadCount(currentDayData == null || currentDayData.get("uploadCount") == null
                    ? 0L
                    : ((Number) currentDayData.get("uploadCount")).longValue());
            item.setActiveUserCount(currentDayData == null || currentDayData.get("activeUserCount") == null
                    ? 0L
                    : ((Number) currentDayData.get("activeUserCount")).longValue());
            item.setNewUserCount(0L);
            dailyStats.add(item);
        }

        PlatformPictureStatsVO result = new PlatformPictureStatsVO();
        result.setTotalPictureCount(totalPictureCount);
        result.setRecentUploadCount(recentUploadCount);
        result.setRecentActiveUserCount(recentActiveUserCount);
        result.setDailyStats(dailyStats);
        return result;
    }

    private void fillAnalyzeQueryWrapper(SpaceAnalyzeRequest request, QueryWrapper<Picture> queryWrapper) {
        if (request == null) {
            return;
        }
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
        throw new IllegalArgumentException("\u672a\u6307\u5b9a\u67e5\u8be2\u8303\u56f4");
    }
    private int normalizeDays(Integer days) {
        if (days == null) {
            return 7;
        }
        return Math.min(Math.max(days, 1), 30);
    }
}
