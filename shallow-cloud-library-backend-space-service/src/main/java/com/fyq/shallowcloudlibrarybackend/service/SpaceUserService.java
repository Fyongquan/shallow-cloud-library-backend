package com.fyq.shallowcloudlibrarybackend.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.fyq.shallowcloudlibrarybackend.model.dto.spaceuser.SpaceUserAddRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.spaceuser.SpaceUserQueryRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.SpaceUser;
import com.fyq.shallowcloudlibrarybackend.model.vo.SpaceUserVO;
import java.util.List;
import jakarta.servlet.http.HttpServletRequest;

/**
* @author 付yq
* @description 针对表【space_user(空间用户关联)】的数据库操作Service
* @createDate 2025-10-07 20:46:15
*/
public interface SpaceUserService extends IService<SpaceUser> {

    long addSpaceUser(SpaceUserAddRequest spaceUserAddRequest);

    void validSpaceUser(SpaceUser spaceUser, boolean add);

    SpaceUserVO getSpaceUserVO(SpaceUser spaceUser, HttpServletRequest request);

    List<SpaceUserVO> getSpaceUserVOList(List<SpaceUser> spaceUserList);

    QueryWrapper<SpaceUser> getQueryWrapper(SpaceUserQueryRequest spaceUserQueryRequest);
}
