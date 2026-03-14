package org.fyq.shallowcloudlibrarybackendserviceclient.service;

import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.constant.UserConstant;
import com.fyq.shallowcloudlibrarybackend.exception.BusinessException;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.vo.UserVO;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.BeanUtils;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;
import java.util.Map;
import java.util.Set;

@FeignClient(name = "shallow-cloud-library-backend-user-service", path = "/api/inner")
public interface UserFeignClient {

    @GetMapping("/get/id")
    User getById(@RequestParam("userId") Long userId);

    @GetMapping("/get/vo/id")
    UserVO getUserVOById(@RequestParam("userId") Long userId);

    @PostMapping("/list/ids")
    List<User> listByIds(@RequestBody Set<Long> userIdSet);

    default User getLoginUser(HttpServletRequest request) {
        User currentUser = getUserFromRequest(request);
        if (currentUser.getId() == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        return currentUser;
    }

    default User getUserFromRequest(HttpServletRequest request) {
        String userIdStr = request.getHeader("userId");
        String userAccount = request.getHeader("userAccount");
        String userRole = request.getHeader("userRole");
        if (StringUtils.hasText(userIdStr)) {
            return buildUser(userIdStr, userAccount, userRole);
        }
        HttpSession session = request.getSession(false);
        if (session != null) {
            Object loginUserObj = session.getAttribute(UserConstant.USER_LOGIN_STATE);
            if (loginUserObj instanceof User user && user.getId() != null) {
                return user;
            }
            if (loginUserObj instanceof Map<?, ?> userMap) {
                return buildUser(
                        userMap.get("id") == null ? null : String.valueOf(userMap.get("id")),
                        userMap.get("userAccount") == null ? null : String.valueOf(userMap.get("userAccount")),
                        userMap.get("userRole") == null ? null : String.valueOf(userMap.get("userRole"))
                );
            }
        }
        throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
    }

    default User buildUser(String userIdStr, String userAccount, String userRole) {
        if (!StringUtils.hasText(userIdStr)) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        try {
            User currentUser = new User();
            currentUser.setId(Long.parseLong(userIdStr));
            currentUser.setUserAccount(userAccount);
            currentUser.setUserRole(userRole);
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
