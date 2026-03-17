package com.fyq.shallowcloudlibrarybackend.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fyq.shallowcloudlibrarybackend.common.BaseResponse;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.common.ResultUtils;
import com.fyq.shallowcloudlibrarybackend.exception.ThrowUtils;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.UserMessageQueryRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.UserMessageReadAllRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.UserMessageReadRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.vo.MessageVO;
import com.fyq.shallowcloudlibrarybackend.service.MessageService;
import com.fyq.shallowcloudlibrarybackend.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/message")
public class MessageController {

    private final MessageService messageService;

    private final UserService userService;

    public MessageController(MessageService messageService, UserService userService) {
        this.messageService = messageService;
        this.userService = userService;
    }

    @PostMapping("/list/page/vo")
    public BaseResponse<Page<MessageVO>> listMessageVOByPage(@RequestBody UserMessageQueryRequest queryRequest,
                                                             HttpServletRequest request) {
        ThrowUtils.throwIf(queryRequest == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser(request);
        return ResultUtils.success(messageService.listMessageVOByPage(queryRequest, loginUser));
    }

    @PostMapping("/read")
    public BaseResponse<Boolean> readMessage(@RequestBody UserMessageReadRequest readRequest,
                                             HttpServletRequest request) {
        ThrowUtils.throwIf(readRequest == null || readRequest.getId() == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser(request);
        return ResultUtils.success(messageService.readMessage(readRequest.getId(), loginUser));
    }

    @PostMapping("/read/all")
    public BaseResponse<Boolean> readAll(@RequestBody(required = false) UserMessageReadAllRequest readAllRequest,
                                         HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        return ResultUtils.success(messageService.readAll(readAllRequest, loginUser));
    }

    @GetMapping("/unread/count")
    public BaseResponse<Long> countUnread(HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        return ResultUtils.success(messageService.countUnread(loginUser));
    }
}
