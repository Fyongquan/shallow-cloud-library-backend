package com.fyq.shallowcloudlibrarybackend.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.ObjectUtil;
import com.fyq.shallowcloudlibrarybackend.mapper.SpaceUserMapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.exception.BusinessException;
import com.fyq.shallowcloudlibrarybackend.exception.ThrowUtils;
import com.fyq.shallowcloudlibrarybackend.model.dto.spaceuser.SpaceUserAddRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.spaceuser.SpaceUserQueryRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.Space;
import com.fyq.shallowcloudlibrarybackend.model.entity.SpaceUser;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.enums.SpaceRoleEnum;
import com.fyq.shallowcloudlibrarybackend.model.enums.SpaceTypeEnum;
import com.fyq.shallowcloudlibrarybackend.model.vo.SpaceUserVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.SpaceVO;
import com.fyq.shallowcloudlibrarybackend.service.SpaceService;
import com.fyq.shallowcloudlibrarybackend.service.SpaceUserService;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import jakarta.servlet.http.HttpServletRequest;
import org.fyq.shallowcloudlibrarybackendserviceclient.service.UserFeignClient;
import org.springframework.beans.BeanUtils;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

/**
* @author 付yq
* @description 针对表【space_user(空间用户关联)】的数据库操作Service实现
* @createDate 2025-10-07 20:46:15
*/
@Service
public class SpaceUserServiceImpl extends ServiceImpl<SpaceUserMapper, SpaceUser>
    implements SpaceUserService {

    private final UserFeignClient userFeignClient;

    private final SpaceService spaceService;

    public SpaceUserServiceImpl(UserFeignClient userFeignClient, @Lazy SpaceService spaceService) {
        this.userFeignClient = userFeignClient;
        this.spaceService = spaceService;
    }

    @Override
    public long addSpaceUser(SpaceUserAddRequest spaceUserAddRequest) {
        ThrowUtils.throwIf(spaceUserAddRequest == null, ErrorCode.PARAMS_ERROR);
        SpaceUser spaceUser = new SpaceUser();
        BeanUtils.copyProperties(spaceUserAddRequest, spaceUser);
        if (spaceUser.getSpaceRole() == null) {
            spaceUser.setSpaceRole(SpaceRoleEnum.VIEWER.getValue());
        }
        validSpaceUser(spaceUser, true);
        boolean result = this.save(spaceUser);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return spaceUser.getId();
    }

    @Override
    public void validSpaceUser(SpaceUser spaceUser, boolean add) {
        ThrowUtils.throwIf(spaceUser == null, ErrorCode.PARAMS_ERROR);
        Long spaceId = spaceUser.getSpaceId();
        Long userId = spaceUser.getUserId();
        if (add) {
            ThrowUtils.throwIf(ObjectUtil.hasEmpty(spaceId, userId), ErrorCode.PARAMS_ERROR);
            User user = userFeignClient.getById(userId);
            ThrowUtils.throwIf(user == null, ErrorCode.NOT_FOUND_ERROR, "用户不存在");
            Space space = spaceService.getById(spaceId);
            ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
            ThrowUtils.throwIf(!SpaceTypeEnum.TEAM.getValue().equals(space.getSpaceType()),
                    ErrorCode.OPERATION_ERROR, "仅团队空间支持成员管理");
            boolean exists = this.lambdaQuery()
                    .eq(SpaceUser::getSpaceId, spaceId)
                    .eq(SpaceUser::getUserId, userId)
                    .exists();
            ThrowUtils.throwIf(exists, ErrorCode.OPERATION_ERROR, "该用户已加入当前空间");
        }
        String spaceRole = spaceUser.getSpaceRole();
        if (spaceRole != null && SpaceRoleEnum.getEnumByValue(spaceRole) == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "空间角色不存在");
        }
    }

    @Override
    public SpaceUserVO getSpaceUserVO(SpaceUser spaceUser, HttpServletRequest request) {
        SpaceUserVO spaceUserVO = SpaceUserVO.objToVo(spaceUser);
        Long userId = spaceUser.getUserId();
        if (userId != null && userId > 0) {
            User user = userFeignClient.getById(userId);
            spaceUserVO.setUser(userFeignClient.getUserVO(user));
        }
        Long spaceId = spaceUser.getSpaceId();
        if (spaceId != null && spaceId > 0) {
            Space space = spaceService.getById(spaceId);
            if (space != null) {
                spaceUserVO.setSpace(spaceService.getSpaceVO(space, request));
            }
        }
        return spaceUserVO;
    }

    @Override
    public List<SpaceUserVO> getSpaceUserVOList(List<SpaceUser> spaceUserList) {
        if (CollUtil.isEmpty(spaceUserList)) {
            return Collections.emptyList();
        }
        Set<Long> userIdSet = spaceUserList.stream().map(SpaceUser::getUserId).collect(Collectors.toSet());
        Set<Long> spaceIdSet = spaceUserList.stream().map(SpaceUser::getSpaceId).collect(Collectors.toSet());
        Map<Long, List<User>> userIdUserMap = userFeignClient.listByIds(userIdSet).stream()
                .collect(Collectors.groupingBy(User::getId));
        Map<Long, List<Space>> spaceIdSpaceMap = spaceService.listByIds(spaceIdSet).stream()
                .collect(Collectors.groupingBy(Space::getId));
        return spaceUserList.stream()
                // 已删除的空间不再返回给前端，避免侧边栏残留空菜单项
                .filter(spaceUser -> {
                    Long spaceId = spaceUser.getSpaceId();
                    return spaceId != null
                            && spaceIdSpaceMap.containsKey(spaceId)
                            && CollUtil.isNotEmpty(spaceIdSpaceMap.get(spaceId));
                })
                .map(spaceUser -> {
                    SpaceUserVO spaceUserVO = SpaceUserVO.objToVo(spaceUser);
                    Long userId = spaceUserVO.getUserId();
                    Long spaceId = spaceUserVO.getSpaceId();
                    User user = null;
                    if (userId != null && userIdUserMap.containsKey(userId)) {
                        user = userIdUserMap.get(userId).get(0);
                    }
                    spaceUserVO.setUser(userFeignClient.getUserVO(user));
                    Space space = spaceIdSpaceMap.get(spaceId).get(0);
                    spaceUserVO.setSpace(SpaceVO.objToVo(space));
                    return spaceUserVO;
                })
                .collect(Collectors.toList());
    }

    @Override
    public QueryWrapper<SpaceUser> getQueryWrapper(SpaceUserQueryRequest spaceUserQueryRequest) {
        QueryWrapper<SpaceUser> queryWrapper = new QueryWrapper<>();
        if (spaceUserQueryRequest == null) {
            return queryWrapper;
        }
        queryWrapper.eq(ObjUtil.isNotEmpty(spaceUserQueryRequest.getId()), "id", spaceUserQueryRequest.getId())
                .eq(ObjUtil.isNotEmpty(spaceUserQueryRequest.getSpaceId()), "spaceId", spaceUserQueryRequest.getSpaceId())
                .eq(ObjUtil.isNotEmpty(spaceUserQueryRequest.getUserId()), "userId", spaceUserQueryRequest.getUserId())
                .eq(ObjUtil.isNotEmpty(spaceUserQueryRequest.getSpaceRole()), "spaceRole", spaceUserQueryRequest.getSpaceRole());
        return queryWrapper;
    }
}




