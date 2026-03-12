package org.fyq.shallowcloudlibrarybackenduserservice.controller;

import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.exception.ThrowUtils;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.vo.UserVO;
import com.fyq.shallowcloudlibrarybackend.service.UserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/inner")
public class UserInnerController {

    private final UserService userService;

    public UserInnerController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/get/id")
    public User getById(@RequestParam("userId") Long userId) {
        ThrowUtils.throwIf(userId == null || userId <= 0, ErrorCode.PARAMS_ERROR);
        return userService.getById(userId);
    }

    @GetMapping("/get/vo/id")
    public UserVO getUserVOById(@RequestParam("userId") Long userId) {
        ThrowUtils.throwIf(userId == null || userId <= 0, ErrorCode.PARAMS_ERROR);
        return userService.getUserVO(userService.getById(userId));
    }

    @PostMapping("/list/ids")
    public List<User> listByIds(@RequestBody Set<Long> userIdSet) {
        ThrowUtils.throwIf(userIdSet == null || userIdSet.isEmpty(), ErrorCode.PARAMS_ERROR);
        return userService.listByIds(userIdSet);
    }
}
