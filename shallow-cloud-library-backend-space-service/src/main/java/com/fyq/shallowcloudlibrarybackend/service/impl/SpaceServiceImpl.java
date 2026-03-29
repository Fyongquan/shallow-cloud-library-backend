package com.fyq.shallowcloudlibrarybackend.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.ObjUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.constant.CommonConstant;
import com.fyq.shallowcloudlibrarybackend.constant.SpaceUserPermissionConstant;
import com.fyq.shallowcloudlibrarybackend.constant.UserConstant;
import com.fyq.shallowcloudlibrarybackend.exception.BusinessException;
import com.fyq.shallowcloudlibrarybackend.exception.ThrowUtils;
import com.fyq.shallowcloudlibrarybackend.mapper.SpaceMapper;
import com.fyq.shallowcloudlibrarybackend.model.dto.space.SpaceAddRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.space.SpaceQueryRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.space.SpaceUpgradeRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.Space;
import com.fyq.shallowcloudlibrarybackend.model.entity.SpaceUser;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.enums.SpaceLevelEnum;
import com.fyq.shallowcloudlibrarybackend.model.enums.SpaceRoleEnum;
import com.fyq.shallowcloudlibrarybackend.model.enums.SpaceTypeEnum;
import com.fyq.shallowcloudlibrarybackend.model.vo.SpaceVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.UserVO;
import com.fyq.shallowcloudlibrarybackend.service.SpaceService;
import com.fyq.shallowcloudlibrarybackend.service.SpaceUserService;
import java.util.ArrayList;
import java.util.Date;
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
* @description 针对表【space(空间)】的数据库操作Service实现
* @createDate 2025-10-07 20:46:12
*/
@Service
public class SpaceServiceImpl extends ServiceImpl<SpaceMapper, Space>
        implements SpaceService {

    private final UserFeignClient userFeignClient;

    private final SpaceUserService spaceUserService;

    public SpaceServiceImpl(UserFeignClient userFeignClient, @Lazy SpaceUserService spaceUserService) {
        this.userFeignClient = userFeignClient;
        this.spaceUserService = spaceUserService;
    }

    @Override
    public long addSpace(SpaceAddRequest spaceAddRequest, User loginUser) {
        ThrowUtils.throwIf(spaceAddRequest == null, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR);
        Space space = new Space();
        BeanUtils.copyProperties(spaceAddRequest, space);
        if (StrUtil.isBlank(space.getSpaceName())) {
            space.setSpaceName("默认空间");
        }
        if (space.getSpaceLevel() == null) {
            space.setSpaceLevel(SpaceLevelEnum.COMMON.getValue());
        }
        if (space.getSpaceType() == null) {
            space.setSpaceType(SpaceTypeEnum.PRIVATE.getValue());
        }
        fillSpaceBySpaceLevel(space);
        space.setUserId(loginUser.getId());
        space.setTotalCount(0L);
        space.setTotalSize(0L);
        validSpace(space, true);
        if (!isAdmin(loginUser)) {
            ThrowUtils.throwIf(!SpaceLevelEnum.COMMON.getValue().equals(space.getSpaceLevel()),
                    ErrorCode.NO_AUTH_ERROR, "普通用户只能创建普通版空间");
        }
        boolean exists = this.lambdaQuery()
                .eq(Space::getUserId, loginUser.getId())
                .eq(Space::getSpaceType, space.getSpaceType())
                .exists();
        ThrowUtils.throwIf(exists, ErrorCode.OPERATION_ERROR, "每个用户每种空间类型只能创建一个空间");
        boolean result = this.save(space);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR, "创建空间失败");
        if (SpaceTypeEnum.TEAM.getValue().equals(space.getSpaceType())) {
            SpaceUser spaceUser = new SpaceUser();
            spaceUser.setSpaceId(space.getId());
            spaceUser.setUserId(loginUser.getId());
            spaceUser.setSpaceRole(SpaceRoleEnum.ADMIN.getValue());
            boolean saveResult = spaceUserService.save(spaceUser);
            ThrowUtils.throwIf(!saveResult, ErrorCode.OPERATION_ERROR, "创建团队成员记录失败");
        }
        return space.getId();
    }

    @Override
    public boolean upgradeSpace(SpaceUpgradeRequest spaceUpgradeRequest, User loginUser) {
        ThrowUtils.throwIf(spaceUpgradeRequest == null || spaceUpgradeRequest.getId() == null
                        || spaceUpgradeRequest.getId() <= 0,
                ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR);

        Space oldSpace = this.getById(spaceUpgradeRequest.getId());
        ThrowUtils.throwIf(oldSpace == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");

        // 空间升级仅允许平台管理员或空间创建者执行
        boolean canUpgrade = isAdmin(loginUser) || loginUser.getId().equals(oldSpace.getUserId());
        ThrowUtils.throwIf(!canUpgrade, ErrorCode.NO_AUTH_ERROR, "仅空间创建者可升级空间");

        SpaceLevelEnum currentLevelEnum = SpaceLevelEnum.getEnumByValue(oldSpace.getSpaceLevel());
        ThrowUtils.throwIf(currentLevelEnum == null, ErrorCode.SYSTEM_ERROR, "当前空间等级异常");

        Integer targetLevelValue = spaceUpgradeRequest.getTargetSpaceLevel();
        if (targetLevelValue == null) {
            targetLevelValue = currentLevelEnum.getValue() + 1;
        }
        SpaceLevelEnum targetLevelEnum = SpaceLevelEnum.getEnumByValue(targetLevelValue);
        ThrowUtils.throwIf(targetLevelEnum == null, ErrorCode.PARAMS_ERROR, "目标空间等级不存在");
        ThrowUtils.throwIf(targetLevelEnum.getValue() <= currentLevelEnum.getValue(),
                ErrorCode.PARAMS_ERROR, "目标空间等级必须高于当前等级");

        Space updateSpace = new Space();
        updateSpace.setId(oldSpace.getId());
        updateSpace.setSpaceLevel(targetLevelEnum.getValue());
        updateSpace.setMaxCount(targetLevelEnum.getMaxCount());
        updateSpace.setMaxSize(targetLevelEnum.getMaxSize());
        updateSpace.setEditTime(new Date());
        return this.updateById(updateSpace);
    }

    @Override
    public void validSpace(Space space, boolean add) {
        ThrowUtils.throwIf(space == null, ErrorCode.PARAMS_ERROR);
        String spaceName = space.getSpaceName();
        Integer spaceLevel = space.getSpaceLevel();
        Integer spaceType = space.getSpaceType();
        SpaceLevelEnum spaceLevelEnum = SpaceLevelEnum.getEnumByValue(spaceLevel);
        SpaceTypeEnum spaceTypeEnum = SpaceTypeEnum.getEnumByValue(spaceType);
        if (add) {
            ThrowUtils.throwIf(StrUtil.isBlank(spaceName), ErrorCode.PARAMS_ERROR, "空间名称不能为空");
            ThrowUtils.throwIf(spaceLevel == null, ErrorCode.PARAMS_ERROR, "空间级别不能为空");
            ThrowUtils.throwIf(spaceType == null, ErrorCode.PARAMS_ERROR, "空间类型不能为空");
        }
        if (StrUtil.isNotBlank(spaceName)) {
            ThrowUtils.throwIf(spaceName.length() > 30, ErrorCode.PARAMS_ERROR, "空间名称过长");
        }
        if (spaceLevel != null) {
            ThrowUtils.throwIf(spaceLevelEnum == null, ErrorCode.PARAMS_ERROR, "空间级别不存在");
        }
        if (spaceType != null) {
            ThrowUtils.throwIf(spaceTypeEnum == null, ErrorCode.PARAMS_ERROR, "空间类型不存在");
        }
        ThrowUtils.throwIf(space.getMaxSize() != null && space.getMaxSize() < 0, ErrorCode.PARAMS_ERROR, "空间容量非法");
        ThrowUtils.throwIf(space.getMaxCount() != null && space.getMaxCount() < 0, ErrorCode.PARAMS_ERROR, "空间数量非法");
        ThrowUtils.throwIf(space.getTotalSize() != null && space.getTotalSize() < 0, ErrorCode.PARAMS_ERROR, "已用容量非法");
        ThrowUtils.throwIf(space.getTotalCount() != null && space.getTotalCount() < 0, ErrorCode.PARAMS_ERROR, "已用数量非法");
    }

    @Override
    public SpaceVO getSpaceVO(Space space, HttpServletRequest request) {
        SpaceVO spaceVO = SpaceVO.objToVo(space);
        Long userId = space.getUserId();
        if (userId != null && userId > 0) {
            User user = userFeignClient.getById(userId);
            UserVO userVO = userFeignClient.getUserVO(user);
            spaceVO.setUser(userVO);
        }
        List<String> permissionList = new ArrayList<>();
        permissionList.add(SpaceUserPermissionConstant.PICTURE_VIEW);
        try {
            User loginUser = userFeignClient.getLoginUser(request);
            if (loginUser != null) {
                if (isAdmin(loginUser) || loginUser.getId().equals(space.getUserId())) {
                    permissionList.add(SpaceUserPermissionConstant.PICTURE_UPLOAD);
                    permissionList.add(SpaceUserPermissionConstant.PICTURE_EDIT);
                    permissionList.add(SpaceUserPermissionConstant.PICTURE_DELETE);
                    permissionList.add(SpaceUserPermissionConstant.SPACE_USER_MANAGE);
                } else if (SpaceTypeEnum.TEAM.getValue().equals(space.getSpaceType())) {
                    SpaceUser spaceUser = spaceUserService.lambdaQuery()
                            .eq(SpaceUser::getSpaceId, space.getId())
                            .eq(SpaceUser::getUserId, loginUser.getId())
                            .one();
                    if (spaceUser != null) {
                        String spaceRole = spaceUser.getSpaceRole();
                        if (SpaceRoleEnum.ADMIN.getValue().equals(spaceRole)) {
                            permissionList.add(SpaceUserPermissionConstant.PICTURE_UPLOAD);
                            permissionList.add(SpaceUserPermissionConstant.PICTURE_EDIT);
                            permissionList.add(SpaceUserPermissionConstant.PICTURE_DELETE);
                            permissionList.add(SpaceUserPermissionConstant.SPACE_USER_MANAGE);
                        } else if (SpaceRoleEnum.EDITOR.getValue().equals(spaceRole)) {
                            permissionList.add(SpaceUserPermissionConstant.PICTURE_UPLOAD);
                            permissionList.add(SpaceUserPermissionConstant.PICTURE_EDIT);
                        }
                    }
                }
            }
        } catch (RuntimeException ignored) {
            // 未登录时仅返回基础查看权限
        }
        spaceVO.setPermissionList(permissionList);
        return spaceVO;
    }

    @Override
    public Page<SpaceVO> getSpaceVOPage(Page<Space> spacePage, HttpServletRequest request) {
        List<Space> spaceList = spacePage.getRecords();
        Page<SpaceVO> spaceVOPage = new Page<>(spacePage.getCurrent(), spacePage.getSize(), spacePage.getTotal());
        if (CollUtil.isEmpty(spaceList)) {
            return spaceVOPage;
        }
        List<SpaceVO> spaceVOList = spaceList.stream()
                .map(space -> getSpaceVO(space, request))
                .collect(Collectors.toList());
        Set<Long> userIdSet = spaceList.stream().map(Space::getUserId).collect(Collectors.toSet());
        Map<Long, List<User>> userIdUserMap = userFeignClient.listByIds(userIdSet).stream()
                .collect(Collectors.groupingBy(User::getId));
        spaceVOList.forEach(spaceVO -> {
            Long userId = spaceVO.getUserId();
            User user = null;
            if (userId != null && userIdUserMap.containsKey(userId)) {
                user = userIdUserMap.get(userId).get(0);
            }
            spaceVO.setUser(userFeignClient.getUserVO(user));
        });
        spaceVOPage.setRecords(spaceVOList);
        return spaceVOPage;
    }

    @Override
    public QueryWrapper<Space> getQueryWrapper(SpaceQueryRequest spaceQueryRequest) {
        QueryWrapper<Space> queryWrapper = new QueryWrapper<>();
        if (spaceQueryRequest == null) {
            return queryWrapper;
        }
        Long id = spaceQueryRequest.getId();
        String spaceName = spaceQueryRequest.getSpaceName();
        Integer spaceLevel = spaceQueryRequest.getSpaceLevel();
        Integer spaceType = spaceQueryRequest.getSpaceType();
        Long userId = spaceQueryRequest.getUserId();
        String sortField = spaceQueryRequest.getSortField();
        String sortOrder = spaceQueryRequest.getSortOrder();
        queryWrapper.eq(ObjUtil.isNotEmpty(id), "id", id)
                .eq(ObjUtil.isNotEmpty(userId), "userId", userId)
                .like(StrUtil.isNotBlank(spaceName), "spaceName", spaceName)
                .eq(ObjUtil.isNotEmpty(spaceLevel), "spaceLevel", spaceLevel)
                .eq(ObjUtil.isNotEmpty(spaceType), "spaceType", spaceType);
        queryWrapper.orderBy(StrUtil.isNotBlank(sortField),
                CommonConstant.SORT_ORDER_ASC.equals(sortOrder), sortField);
        return queryWrapper;
    }

    @Override
    public void fillSpaceBySpaceLevel(Space space) {
        if (space == null || space.getSpaceLevel() == null) {
            return;
        }
        SpaceLevelEnum spaceLevelEnum = SpaceLevelEnum.getEnumByValue(space.getSpaceLevel());
        if (spaceLevelEnum == null) {
            return;
        }
        if (space.getMaxSize() == null) {
            space.setMaxSize(spaceLevelEnum.getMaxSize());
        }
        if (space.getMaxCount() == null) {
            space.setMaxCount(spaceLevelEnum.getMaxCount());
        }
    }

    @Override
    public void checkSpaceAuth(User loginUser, Space space) {
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR);
        ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR);
        if (isAdmin(loginUser) || loginUser.getId().equals(space.getUserId())) {
            return;
        }
        if (SpaceTypeEnum.TEAM.getValue().equals(space.getSpaceType())) {
            boolean exists = spaceUserService.lambdaQuery()
                    .eq(SpaceUser::getSpaceId, space.getId())
                    .eq(SpaceUser::getUserId, loginUser.getId())
                    .exists();
            if (exists) {
                return;
            }
        }
        throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
    }

    @Override
    public boolean canManageSpaceUser(User loginUser, Space space) {
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR);
        ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR);
        if (isAdmin(loginUser) || loginUser.getId().equals(space.getUserId())) {
            return true;
        }
        if (!SpaceTypeEnum.TEAM.getValue().equals(space.getSpaceType())) {
            return false;
        }
        SpaceUser spaceUser = spaceUserService.lambdaQuery()
                .eq(SpaceUser::getSpaceId, space.getId())
                .eq(SpaceUser::getUserId, loginUser.getId())
                .one();
        return spaceUser != null && SpaceRoleEnum.ADMIN.getValue().equals(spaceUser.getSpaceRole());
    }

    @Override
    public boolean hasPermission(User loginUser, Space space, String permission) {
        ThrowUtils.throwIf(loginUser == null, ErrorCode.NOT_LOGIN_ERROR);
        ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR);
        if (isAdmin(loginUser) || loginUser.getId().equals(space.getUserId())) {
            return true;
        }
        if (!SpaceTypeEnum.TEAM.getValue().equals(space.getSpaceType())) {
            return false;
        }
        SpaceUser spaceUser = spaceUserService.lambdaQuery()
                .eq(SpaceUser::getSpaceId, space.getId())
                .eq(SpaceUser::getUserId, loginUser.getId())
                .one();
        if (spaceUser == null) {
            return false;
        }
        String spaceRole = spaceUser.getSpaceRole();
        if (SpaceRoleEnum.ADMIN.getValue().equals(spaceRole)) {
            return true;
        }
        if (SpaceRoleEnum.EDITOR.getValue().equals(spaceRole)) {
            return !SpaceUserPermissionConstant.SPACE_USER_MANAGE.equals(permission)
                    && !SpaceUserPermissionConstant.PICTURE_DELETE.equals(permission);
        }
        return SpaceUserPermissionConstant.PICTURE_VIEW.equals(permission);
    }


    private boolean isAdmin(User loginUser) {
        return loginUser != null && UserConstant.ADMIN_ROLE.equals(loginUser.getUserRole());
    }
}
