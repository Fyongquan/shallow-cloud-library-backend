package org.fyq.shallowcloudlibrarybackenduserservice.controller;

import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.exception.ThrowUtils;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.UserMessageAddRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.UserScoreChangeRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.Message;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.vo.UserVO;
import com.fyq.shallowcloudlibrarybackend.service.MessageService;
import com.fyq.shallowcloudlibrarybackend.service.UserScoreService;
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
    private final MessageService messageService;
    private final UserScoreService userScoreService;

    public UserInnerController(UserService userService,
                               MessageService messageService,
                               UserScoreService userScoreService) {
        this.userService = userService;
        this.messageService = messageService;
        this.userScoreService = userScoreService;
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

    @PostMapping("/message/add")
    public Boolean addMessage(@RequestBody UserMessageAddRequest addRequest) {
        ThrowUtils.throwIf(addRequest == null || addRequest.getUserId() == null, ErrorCode.PARAMS_ERROR);
        messageService.addMessage(addRequest);
        return true;
    }

    @GetMapping("/message/get")
    public Message getMessage(@RequestParam("messageId") Long messageId,
                              @RequestParam("userId") Long userId) {
        ThrowUtils.throwIf(messageId == null || messageId <= 0, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(userId == null || userId <= 0, ErrorCode.PARAMS_ERROR);
        return messageService.getMessageByUser(messageId, userId);
    }

    @PostMapping("/message/read/by-user")
    public Boolean readMessageByUser(@RequestParam("messageId") Long messageId,
                                     @RequestParam("userId") Long userId) {
        ThrowUtils.throwIf(messageId == null || messageId <= 0, ErrorCode.PARAMS_ERROR);
        ThrowUtils.throwIf(userId == null || userId <= 0, ErrorCode.PARAMS_ERROR);
        return messageService.markReadByUser(messageId, userId);
    }

    @PostMapping("/score/change")
    public Boolean changeUserScore(@RequestBody UserScoreChangeRequest request) {
        ThrowUtils.throwIf(request == null || request.getUserId() == null || request.getScoreChange() == null,
                ErrorCode.PARAMS_ERROR);
        return userScoreService.changeUserScore(request);
    }
}
