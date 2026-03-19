package com.fyq.shallowcloudlibrarybackend.controller;

import cn.hutool.core.util.ObjectUtil;
import com.fyq.shallowcloudlibrarybackend.common.BaseResponse;
import com.fyq.shallowcloudlibrarybackend.common.DeleteRequest;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.common.ResultUtils;
import com.fyq.shallowcloudlibrarybackend.constant.UserConstant;
import com.fyq.shallowcloudlibrarybackend.exception.BusinessException;
import com.fyq.shallowcloudlibrarybackend.exception.ThrowUtils;
import com.fyq.shallowcloudlibrarybackend.model.dto.spaceuser.SpaceUserAddRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.spaceuser.SpaceUserEditRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.spaceuser.SpaceUserInviteRespondRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.spaceuser.SpaceUserQueryRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.UserMessageAddRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.Message;
import com.fyq.shallowcloudlibrarybackend.model.entity.Space;
import com.fyq.shallowcloudlibrarybackend.model.entity.SpaceUser;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.enums.MessageTypeEnum;
import com.fyq.shallowcloudlibrarybackend.model.enums.SpaceRoleEnum;
import com.fyq.shallowcloudlibrarybackend.model.vo.SpaceUserVO;
import com.fyq.shallowcloudlibrarybackend.service.SpaceService;
import com.fyq.shallowcloudlibrarybackend.service.SpaceUserService;
import jakarta.servlet.http.HttpServletRequest;
import org.fyq.shallowcloudlibrarybackendserviceclient.service.UserFeignClient;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 空间成员管理
 */
@RestController
@RequestMapping("/spaceUser")
public class SpaceUserController {

    private static final long ROLE_CODE_VIEWER = 1L;
    private static final long ROLE_CODE_EDITOR = 2L;
    private static final long ROLE_CODE_ADMIN = 3L;

    private final SpaceUserService spaceUserService;

    private final SpaceService spaceService;

    private final UserFeignClient userFeignClient;

    public SpaceUserController(SpaceUserService spaceUserService, SpaceService spaceService,
                               UserFeignClient userFeignClient) {
        this.spaceUserService = spaceUserService;
        this.spaceService = spaceService;
        this.userFeignClient = userFeignClient;
    }

    @PostMapping("/add")
    public BaseResponse<Long> addSpaceUser(@RequestBody SpaceUserAddRequest spaceUserAddRequest,
                                           HttpServletRequest request) {
        ThrowUtils.throwIf(spaceUserAddRequest == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userFeignClient.getLoginUser(request);
        Space space = spaceService.getById(spaceUserAddRequest.getSpaceId());
        ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
        ThrowUtils.throwIf(!spaceService.canManageSpaceUser(loginUser, space), ErrorCode.NO_AUTH_ERROR);

        Long inviteeUserId = spaceUserAddRequest.getUserId();
        ThrowUtils.throwIf(inviteeUserId == null || inviteeUserId <= 0, ErrorCode.PARAMS_ERROR, "用户 id 无效");
        ThrowUtils.throwIf(inviteeUserId.equals(loginUser.getId()), ErrorCode.PARAMS_ERROR, "不能邀请自己");

        String spaceRole = normalizeSpaceRole(spaceUserAddRequest.getSpaceRole());
        SpaceUser toCheck = new SpaceUser();
        toCheck.setSpaceId(spaceUserAddRequest.getSpaceId());
        toCheck.setUserId(inviteeUserId);
        toCheck.setSpaceRole(spaceRole);
        spaceUserService.validSpaceUser(toCheck, true);

        UserMessageAddRequest inviteMessage = new UserMessageAddRequest();
        inviteMessage.setUserId(inviteeUserId);
        inviteMessage.setSenderId(loginUser.getId());
        inviteMessage.setMessageType(MessageTypeEnum.SPACE_INVITE.getValue());
        inviteMessage.setPictureId(space.getId());
        inviteMessage.setCommentId(toRoleCode(spaceRole));
        inviteMessage.setContent(String.format("你收到了团队空间邀请：%s（角色：%s）。请在消息中心选择同意或拒绝。",
                space.getSpaceName(), toRoleText(spaceRole)));

        Boolean addResult = userFeignClient.addMessage(inviteMessage);
        ThrowUtils.throwIf(!Boolean.TRUE.equals(addResult), ErrorCode.OPERATION_ERROR, "发送邀请失败");
        return ResultUtils.success(inviteeUserId);
    }

    @PostMapping("/invite/respond")
    public BaseResponse<Boolean> respondInvite(@RequestBody SpaceUserInviteRespondRequest respondRequest,
                                               HttpServletRequest request) {
        ThrowUtils.throwIf(respondRequest == null, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(respondRequest.getMessageId() == null || respondRequest.getMessageId() <= 0,
                ErrorCode.PARAMS_ERROR, "邀请消息 id 无效");
        ThrowUtils.throwIf(respondRequest.getAccept() == null, ErrorCode.PARAMS_ERROR, "请指定同意或拒绝");

        User loginUser = userFeignClient.getLoginUser(request);
        Message inviteMessage = userFeignClient.getMessage(respondRequest.getMessageId(), loginUser.getId());
        ThrowUtils.throwIf(inviteMessage == null, ErrorCode.NOT_FOUND_ERROR, "邀请消息不存在");
        ThrowUtils.throwIf(!MessageTypeEnum.SPACE_INVITE.getValue().equals(inviteMessage.getMessageType()),
                ErrorCode.PARAMS_ERROR, "消息类型不正确");
        ThrowUtils.throwIf(Integer.valueOf(1).equals(inviteMessage.getMessageState()),
                ErrorCode.OPERATION_ERROR, "邀请已处理");

        Long spaceId = inviteMessage.getPictureId();
        ThrowUtils.throwIf(spaceId == null || spaceId <= 0, ErrorCode.PARAMS_ERROR, "邀请空间无效");
        Space space = spaceService.getById(spaceId);
        ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");

        String inviteRole = toSpaceRole(inviteMessage.getCommentId());
        if (Boolean.TRUE.equals(respondRequest.getAccept())) {
            boolean joined = spaceUserService.lambdaQuery()
                    .eq(SpaceUser::getSpaceId, spaceId)
                    .eq(SpaceUser::getUserId, loginUser.getId())
                    .exists();
            if (!joined) {
                SpaceUserAddRequest addRequest = new SpaceUserAddRequest();
                addRequest.setSpaceId(spaceId);
                addRequest.setUserId(loginUser.getId());
                addRequest.setSpaceRole(inviteRole);
                spaceUserService.addSpaceUser(addRequest);
            }
        }

        userFeignClient.readMessageByUser(respondRequest.getMessageId(), loginUser.getId());

        Long inviterId = inviteMessage.getSenderId();
        if (inviterId != null && inviterId > 0 && !inviterId.equals(loginUser.getId())) {
            User inviterFeedbackSender = userFeignClient.getById(loginUser.getId());
            String displayName = inviterFeedbackSender != null && ObjectUtil.isNotEmpty(inviterFeedbackSender.getUserName())
                    ? inviterFeedbackSender.getUserName()
                    : String.valueOf(loginUser.getId());

            UserMessageAddRequest feedback = new UserMessageAddRequest();
            feedback.setUserId(inviterId);
            feedback.setSenderId(loginUser.getId());
            feedback.setMessageType(MessageTypeEnum.SYSTEM.getValue());
            feedback.setContent(Boolean.TRUE.equals(respondRequest.getAccept())
                    ? String.format("用户 %s 已同意加入空间 %s", displayName, space.getSpaceName())
                    : String.format("用户 %s 已拒绝加入空间 %s", displayName, space.getSpaceName()));
            userFeignClient.addMessage(feedback);
        }

        return ResultUtils.success(true);
    }

    @PostMapping("/delete")
    public BaseResponse<Boolean> deleteSpaceUser(@RequestBody DeleteRequest deleteRequest, HttpServletRequest request) {
        if (deleteRequest == null || deleteRequest.getId() == null || deleteRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userFeignClient.getLoginUser(request);
        SpaceUser oldSpaceUser = spaceUserService.getById(deleteRequest.getId());
        ThrowUtils.throwIf(oldSpaceUser == null, ErrorCode.NOT_FOUND_ERROR);
        ThrowUtils.throwIf(oldSpaceUser.getUserId() != null
                        && oldSpaceUser.getUserId().equals(loginUser.getId()),
                ErrorCode.OPERATION_ERROR, "不允许删除自己");
        Space space = spaceService.getById(oldSpaceUser.getSpaceId());
        ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
        ThrowUtils.throwIf(!canDeleteSpaceUser(loginUser, space), ErrorCode.NO_AUTH_ERROR, "仅空间管理员可移除成员");
        boolean result = spaceUserService.removeById(deleteRequest.getId());
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return ResultUtils.success(true);
    }

    @PostMapping("/get")
    public BaseResponse<SpaceUser> getSpaceUser(@RequestBody SpaceUserQueryRequest spaceUserQueryRequest,
                                                HttpServletRequest request) {
        ThrowUtils.throwIf(spaceUserQueryRequest == null, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(ObjectUtil.hasEmpty(spaceUserQueryRequest.getSpaceId(), spaceUserQueryRequest.getUserId()),
                ErrorCode.PARAMS_ERROR);
        User loginUser = userFeignClient.getLoginUser(request);
        Space space = spaceService.getById(spaceUserQueryRequest.getSpaceId());
        ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
        ThrowUtils.throwIf(!spaceService.canManageSpaceUser(loginUser, space), ErrorCode.NO_AUTH_ERROR);
        SpaceUser spaceUser = spaceUserService.getOne(spaceUserService.getQueryWrapper(spaceUserQueryRequest));
        ThrowUtils.throwIf(spaceUser == null, ErrorCode.NOT_FOUND_ERROR);
        return ResultUtils.success(spaceUser);
    }

    @PostMapping("/list")
    public BaseResponse<List<SpaceUserVO>> listSpaceUser(@RequestBody SpaceUserQueryRequest spaceUserQueryRequest,
                                                         HttpServletRequest request) {
        ThrowUtils.throwIf(spaceUserQueryRequest == null, ErrorCode.PARAMS_ERROR);
        Long spaceId = spaceUserQueryRequest.getSpaceId();
        ThrowUtils.throwIf(spaceId == null || spaceId <= 0, ErrorCode.PARAMS_ERROR);
        User loginUser = userFeignClient.getLoginUser(request);
        Space space = spaceService.getById(spaceId);
        ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
        spaceService.checkSpaceAuth(loginUser, space);
        List<SpaceUser> spaceUserList = spaceUserService.list(spaceUserService.getQueryWrapper(spaceUserQueryRequest));
        return ResultUtils.success(spaceUserService.getSpaceUserVOList(spaceUserList));
    }

    @PostMapping("/edit")
    public BaseResponse<Boolean> editSpaceUser(@RequestBody SpaceUserEditRequest spaceUserEditRequest,
                                               HttpServletRequest request) {
        if (spaceUserEditRequest == null || spaceUserEditRequest.getId() == null || spaceUserEditRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userFeignClient.getLoginUser(request);
        SpaceUser oldSpaceUser = spaceUserService.getById(spaceUserEditRequest.getId());
        ThrowUtils.throwIf(oldSpaceUser == null, ErrorCode.NOT_FOUND_ERROR);
        Space space = spaceService.getById(oldSpaceUser.getSpaceId());
        ThrowUtils.throwIf(space == null, ErrorCode.NOT_FOUND_ERROR, "空间不存在");
        ThrowUtils.throwIf(!spaceService.canManageSpaceUser(loginUser, space), ErrorCode.NO_AUTH_ERROR);
        SpaceUser spaceUser = new SpaceUser();
        BeanUtils.copyProperties(spaceUserEditRequest, spaceUser);
        spaceUserService.validSpaceUser(spaceUser, false);
        boolean result = spaceUserService.updateById(spaceUser);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return ResultUtils.success(true);
    }

    @PostMapping("/list/my")
    public BaseResponse<List<SpaceUserVO>> listMyTeamSpace(HttpServletRequest request) {
        User loginUser = userFeignClient.getLoginUser(request);
        SpaceUserQueryRequest spaceUserQueryRequest = new SpaceUserQueryRequest();
        spaceUserQueryRequest.setUserId(loginUser.getId());
        List<SpaceUser> spaceUserList = spaceUserService.list(spaceUserService.getQueryWrapper(spaceUserQueryRequest));
        return ResultUtils.success(spaceUserService.getSpaceUserVOList(spaceUserList));
    }

    private String normalizeSpaceRole(String spaceRole) {
        if (SpaceRoleEnum.getEnumByValue(spaceRole) != null) {
            return spaceRole;
        }
        return SpaceRoleEnum.VIEWER.getValue();
    }

    private Long toRoleCode(String spaceRole) {
        if (SpaceRoleEnum.ADMIN.getValue().equals(spaceRole)) {
            return ROLE_CODE_ADMIN;
        }
        if (SpaceRoleEnum.EDITOR.getValue().equals(spaceRole)) {
            return ROLE_CODE_EDITOR;
        }
        return ROLE_CODE_VIEWER;
    }

    private String toSpaceRole(Long roleCode) {
        if (roleCode == null) {
            return SpaceRoleEnum.VIEWER.getValue();
        }
        if (Long.valueOf(ROLE_CODE_ADMIN).equals(roleCode)) {
            return SpaceRoleEnum.ADMIN.getValue();
        }
        if (Long.valueOf(ROLE_CODE_EDITOR).equals(roleCode)) {
            return SpaceRoleEnum.EDITOR.getValue();
        }
        return SpaceRoleEnum.VIEWER.getValue();
    }

    private String toRoleText(String spaceRole) {
        if (SpaceRoleEnum.ADMIN.getValue().equals(spaceRole)) {
            return "管理员";
        }
        if (SpaceRoleEnum.EDITOR.getValue().equals(spaceRole)) {
            return "编辑者";
        }
        return "浏览者";
    }

    private boolean canDeleteSpaceUser(User loginUser, Space space) {
        if (loginUser == null || loginUser.getId() == null || space == null) {
            return false;
        }
        if (UserConstant.ADMIN_ROLE.equals(loginUser.getUserRole())) {
            return true;
        }
        SpaceUser loginSpaceUser = spaceUserService.lambdaQuery()
                .eq(SpaceUser::getSpaceId, space.getId())
                .eq(SpaceUser::getUserId, loginUser.getId())
                .one();
        return loginSpaceUser != null && SpaceRoleEnum.ADMIN.getValue().equals(loginSpaceUser.getSpaceRole());
    }
}
