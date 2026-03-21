package org.fyq.shallowcloudlibrarybackendserviceclient.service;

import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.constant.AuthConstant;
import com.fyq.shallowcloudlibrarybackend.exception.BusinessException;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.UserMessageAddRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.UserScoreChangeRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.Message;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.vo.UserVO;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.BeanUtils;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Set;

/**
 * @author FuYongquan
 */
@FeignClient(name = "shallow-cloud-library-backend-user-service", path = "/api/inner")
public interface UserFeignClient {

    @GetMapping("/get/id")
    User getById(@RequestParam("userId") Long userId);

    @GetMapping("/get/vo/id")
    UserVO getUserVOById(@RequestParam("userId") Long userId);

    @PostMapping("/list/ids")
    List<User> listByIds(@RequestBody Set<Long> userIdSet);

    @PostMapping("/message/add")
    Boolean addMessage(@RequestBody UserMessageAddRequest addRequest);

    @GetMapping("/message/get")
    Message getMessage(@RequestParam("messageId") Long messageId, @RequestParam("userId") Long userId);

    @PostMapping("/message/read/by-user")
    Boolean readMessageByUser(@RequestParam("messageId") Long messageId, @RequestParam("userId") Long userId);

    @PostMapping("/score/change")
    Boolean changeScore(@RequestBody UserScoreChangeRequest request);

    default User getLoginUser(HttpServletRequest request) {
        User currentUser = getUserFromRequest(request);
        if (currentUser.getId() == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        return currentUser;
    }

    default User getUserFromRequest(HttpServletRequest request) {
        return buildUser(
                request.getAttribute(AuthConstant.USER_ID_ATTRIBUTE),
                request.getAttribute(AuthConstant.USER_ACCOUNT_ATTRIBUTE),
                request.getAttribute(AuthConstant.USER_ROLE_ATTRIBUTE)
        );
    }

    default User buildUser(Object userIdValue, Object userAccountValue, Object userRoleValue) {
        String userIdStr = userIdValue == null ? null : String.valueOf(userIdValue);
        if (!StringUtils.hasText(userIdStr)) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        try {
            User currentUser = new User();
            currentUser.setId(Long.parseLong(userIdStr));
            currentUser.setUserAccount(userAccountValue == null ? null : String.valueOf(userAccountValue));
            currentUser.setUserRole(userRoleValue == null ? null : String.valueOf(userRoleValue));
            return currentUser;
        } catch (NumberFormatException e) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "Invalid user identity format");
        }
    }

    default UserVO getUserVO(User user) {
        if (user == null) {
            return null;
        }
        UserVO userVO = new UserVO();
        BeanUtils.copyProperties(user, userVO);
        return userVO;
    }
}
