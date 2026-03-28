package org.fyq.shallowcloudlibrarybackendspaceservice.controller;

import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.constant.SpaceUserPermissionConstant;
import com.fyq.shallowcloudlibrarybackend.exception.ThrowUtils;
import com.fyq.shallowcloudlibrarybackend.model.entity.Space;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.service.SpaceService;
import org.fyq.shallowcloudlibrarybackendserviceclient.model.SpacePermissionCheckRequest;
import org.fyq.shallowcloudlibrarybackendserviceclient.model.SpacePermissionListRequest;
import org.fyq.shallowcloudlibrarybackendserviceclient.model.SpaceStatsUpdateRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/inner")
public class SpaceInnerController {

    private final SpaceService spaceService;

    public SpaceInnerController(SpaceService spaceService) {
        this.spaceService = spaceService;
    }

    @GetMapping("/get/id")
    public Space getById(@RequestParam("spaceId") Long spaceId) {
        ThrowUtils.throwIf(spaceId == null || spaceId <= 0, ErrorCode.PARAMS_ERROR);
        return spaceService.getById(spaceId);
    }

    @PostMapping("/auth/has_permission")
    public Boolean hasPermission(@RequestBody SpacePermissionCheckRequest request) {
        ThrowUtils.throwIf(request == null || request.getSpaceId() == null || request.getUserId() == null,
                ErrorCode.PARAMS_ERROR);
        Space space = spaceService.getById(request.getSpaceId());
        ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR);
        return spaceService.hasPermission(buildLoginUser(request.getUserId(), request.getUserRole()), space,
                request.getPermission());
    }

    @PostMapping("/auth/get_permission_list")
    public List<String> getPermissionList(@RequestBody SpacePermissionListRequest request) {
        ThrowUtils.throwIf(request == null || request.getSpaceId() == null || request.getUserId() == null,
                ErrorCode.PARAMS_ERROR);
        Space space = spaceService.getById(request.getSpaceId());
        ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR);
        User loginUser = buildLoginUser(request.getUserId(), request.getUserRole());
        List<String> permissionList = new ArrayList<>();
        permissionList.add(SpaceUserPermissionConstant.PICTURE_VIEW);
        if (spaceService.hasPermission(loginUser, space, SpaceUserPermissionConstant.PICTURE_UPLOAD)) {
            permissionList.add(SpaceUserPermissionConstant.PICTURE_UPLOAD);
        }
        if (spaceService.hasPermission(loginUser, space, SpaceUserPermissionConstant.PICTURE_EDIT)) {
            permissionList.add(SpaceUserPermissionConstant.PICTURE_EDIT);
        }
        if (spaceService.hasPermission(loginUser, space, SpaceUserPermissionConstant.PICTURE_DELETE)) {
            permissionList.add(SpaceUserPermissionConstant.PICTURE_DELETE);
        }
        if (spaceService.canManageSpaceUser(loginUser, space)) {
            permissionList.add(SpaceUserPermissionConstant.SPACE_USER_MANAGE);
        }
        return permissionList;
    }

    @PostMapping("/stats/update")
    public Boolean updateStats(@RequestBody SpaceStatsUpdateRequest request) {
        ThrowUtils.throwIf(request == null || request.getSpaceId() == null, ErrorCode.PARAMS_ERROR);
        Space updateSpace = new Space();
        updateSpace.setId(request.getSpaceId());
        updateSpace.setTotalSize(request.getTotalSize());
        updateSpace.setTotalCount(request.getTotalCount());
        return spaceService.updateById(updateSpace);
    }

    @GetMapping("/stats/total_count")
    public Long getTotalSpaceCount() {
        return spaceService.lambdaQuery().count();
    }

    private User buildLoginUser(Long userId, String userRole) {
        User user = new User();
        user.setId(userId);
        user.setUserRole(userRole);
        return user;
    }
}
