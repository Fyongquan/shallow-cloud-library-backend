package org.fyq.shallowcloudlibrarybackendserviceclient.service;

import com.fyq.shallowcloudlibrarybackend.model.dto.space.analyze.SpaceCategoryAnalyzeRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.space.analyze.SpaceSizeAnalyzeRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.space.analyze.SpaceTagAnalyzeRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.space.analyze.SpaceUsageAnalyzeRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.space.analyze.SpaceUserAnalyzeRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.dashboard.PlatformOverviewRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.Picture;
import com.fyq.shallowcloudlibrarybackend.model.vo.dashboard.PlatformPictureStatsVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.space.analyze.SpaceCategoryAnalyzeResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;

@FeignClient(name = "shallow-cloud-library-backend-picture-service", path = "/api/picture/inner")
public interface PictureFeignClient {

    @GetMapping("/get/id")
    Picture getById(@RequestParam("pictureId") Long pictureId);

    @PostMapping("/analyze/picture_obj")
    List<Object> getPictureObjList(@RequestBody SpaceUsageAnalyzeRequest request);

    @PostMapping("/analyze/space_category")
    List<SpaceCategoryAnalyzeResponse> getSpaceCategoryAnalyze(@RequestBody SpaceCategoryAnalyzeRequest request);

    @PostMapping("/analyze/tag_json")
    List<String> getTagsJson(@RequestBody SpaceTagAnalyzeRequest request);

    @PostMapping("/analyze/picture_size")
    List<Long> getPicSizeList(@RequestBody SpaceSizeAnalyzeRequest request);

    @PostMapping("/analyze/query_space_user")
    List<Map<String, Object>> querySpaceUserAnalyze(@RequestBody SpaceUserAnalyzeRequest request);

    @PostMapping("/stats/platform")
    PlatformPictureStatsVO getPlatformPictureStats(@RequestBody PlatformOverviewRequest request);
}
