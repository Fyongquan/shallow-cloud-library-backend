package com.fyq.shallowcloudlibrarybackend.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.fyq.shallowcloudlibrarybackend.model.dto.space.SpaceAddRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.space.SpaceQueryRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.space.SpaceUpgradeRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.Space;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.vo.SpaceVO;
import jakarta.servlet.http.HttpServletRequest;

/**
* @author 付yq
* @description 针对表【space(空间)】的数据库操作Service
* @createDate 2025-10-07 20:46:12
*/
public interface SpaceService extends IService<Space> {

    long addSpace(SpaceAddRequest spaceAddRequest, User loginUser);

    boolean upgradeSpace(SpaceUpgradeRequest spaceUpgradeRequest, User loginUser);

    void validSpace(Space space, boolean add);

    SpaceVO getSpaceVO(Space space, HttpServletRequest request);

    Page<SpaceVO> getSpaceVOPage(Page<Space> spacePage, HttpServletRequest request);

    QueryWrapper<Space> getQueryWrapper(SpaceQueryRequest spaceQueryRequest);

    void fillSpaceBySpaceLevel(Space space);

    void checkSpaceAuth(User loginUser, Space space);

    boolean canManageSpaceUser(User loginUser, Space space);

    boolean hasPermission(User loginUser, Space space, String permission);
}
