package com.fyq.shallowcloudlibrarybackend.service;

import com.baomidou.mybatisplus.extension.service.IService;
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
import java.util.List;

/**
 * 空间分析服务
 */
public interface SpaceAnalyzeService extends IService<Space> {

    SpaceUsageAnalyzeResponse getSpaceUsageAnalyze(SpaceUsageAnalyzeRequest spaceUsageAnalyzeRequest, User loginUser);

    List<SpaceCategoryAnalyzeResponse> getSpaceCategoryAnalyze(SpaceCategoryAnalyzeRequest spaceCategoryAnalyzeRequest,
                                                               User loginUser);

    List<SpaceTagAnalyzeResponse> getSpaceTagAnalyze(SpaceTagAnalyzeRequest spaceTagAnalyzeRequest, User loginUser);

    List<SpaceSizeAnalyzeResponse> getSpaceSizeAnalyze(SpaceSizeAnalyzeRequest spaceSizeAnalyzeRequest, User loginUser);

    List<SpaceUserAnalyzeResponse> getSpaceUserAnalyze(SpaceUserAnalyzeRequest spaceUserAnalyzeRequest, User loginUser);

    List<Space> getSpaceRankAnalyze(SpaceRankAnalyzeRequest spaceRankAnalyzeRequest, User loginUser);
}
