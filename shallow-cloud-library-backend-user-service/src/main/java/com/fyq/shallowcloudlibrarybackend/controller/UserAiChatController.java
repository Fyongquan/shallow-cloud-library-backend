package com.fyq.shallowcloudlibrarybackend.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fyq.shallowcloudlibrarybackend.common.BaseResponse;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.common.ResultUtils;
import com.fyq.shallowcloudlibrarybackend.exception.BusinessException;
import com.fyq.shallowcloudlibrarybackend.exception.ThrowUtils;
import com.fyq.shallowcloudlibrarybackend.model.dto.ai.AiChatMessageQueryRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.ai.AiChatRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.ai.AiChatSessionCreateRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.ai.AiChatSessionDeleteRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.ai.AiChatSessionPinRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.ai.AiChatSessionQueryRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.ai.AiChatSessionRenameRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.vo.ai.AiChatMessageVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.ai.AiChatSessionVO;
import com.fyq.shallowcloudlibrarybackend.service.UserAiChatService;
import com.fyq.shallowcloudlibrarybackend.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;

@RestController
@RequestMapping("/userAIChat")
public class UserAiChatController {

    private final UserAiChatService userAiChatService;

    private final UserService userService;

    public UserAiChatController(UserAiChatService userAiChatService, UserService userService) {
        this.userAiChatService = userAiChatService;
        this.userService = userService;
    }

    @PostMapping("/getNewChatId")
    public BaseResponse<String> getNewChatId(@RequestBody(required = false) AiChatSessionCreateRequest createRequest,
                                             HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        String chatType = createRequest == null ? null : createRequest.getChatType();
        return ResultUtils.success(userAiChatService.getNewChatId(chatType, loginUser));
    }

    @PostMapping("/chat")
    public BaseResponse<String> doChat(@RequestBody AiChatRequest chatRequest, HttpServletRequest request) {
        ThrowUtils.throwIf(chatRequest == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser(request);
        return ResultUtils.success(userAiChatService.doChat(chatRequest, loginUser));
    }

    @GetMapping(value = "/chat/sse", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter doChatSse(@RequestParam("chatId") String chatId,
                                @RequestParam(value = "chatType", required = false) String chatType,
                                @RequestParam("userMessage") String userMessage,
                                HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        AiChatRequest chatRequest = new AiChatRequest();
        chatRequest.setChatId(chatId);
        chatRequest.setChatType(chatType);
        chatRequest.setUserMessage(userMessage);

        SseEmitter emitter = new SseEmitter(120_000L);
        CompletableFuture.runAsync(() -> {
            try {
                userAiChatService.doChatStream(chatRequest, loginUser, delta -> sendEvent(emitter, "message", delta));
                sendEvent(emitter, "done", "done");
                emitter.complete();
            } catch (BusinessException e) {
                sendEvent(emitter, "business-error", e.getMessage());
                emitter.complete();
            } catch (Exception e) {
                sendEvent(emitter, "business-error", "AI 流式回复失败");
                emitter.complete();
            }
        });
        return emitter;
    }

    @PostMapping("/getAllUserChatHis")
    public BaseResponse<Page<AiChatSessionVO>> getAllUserChatHis(
            @RequestBody(required = false) AiChatSessionQueryRequest queryRequest,
            HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        return ResultUtils.success(userAiChatService.listMyChatSessionByPage(queryRequest, loginUser));
    }

    @PostMapping("/getChatHisVoPage")
    public BaseResponse<Page<AiChatMessageVO>> getChatHisVoPage(@RequestBody AiChatMessageQueryRequest queryRequest,
                                                                HttpServletRequest request) {
        ThrowUtils.throwIf(queryRequest == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser(request);
        return ResultUtils.success(userAiChatService.listChatMessageByPage(queryRequest, loginUser));
    }

    @PostMapping("/session/rename")
    public BaseResponse<Boolean> renameSession(@RequestBody AiChatSessionRenameRequest renameRequest,
                                               HttpServletRequest request) {
        ThrowUtils.throwIf(renameRequest == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser(request);
        return ResultUtils.success(userAiChatService.renameSession(renameRequest, loginUser));
    }

    @PostMapping("/session/pin")
    public BaseResponse<Boolean> pinSession(@RequestBody AiChatSessionPinRequest pinRequest,
                                            HttpServletRequest request) {
        ThrowUtils.throwIf(pinRequest == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser(request);
        return ResultUtils.success(userAiChatService.pinSession(pinRequest, loginUser));
    }

    @PostMapping("/session/delete")
    public BaseResponse<Boolean> deleteSession(@RequestBody AiChatSessionDeleteRequest deleteRequest,
                                               HttpServletRequest request) {
        ThrowUtils.throwIf(deleteRequest == null, ErrorCode.PARAMS_ERROR);
        User loginUser = userService.getLoginUser(request);
        return ResultUtils.success(userAiChatService.deleteSession(deleteRequest, loginUser));
    }

    private void sendEvent(SseEmitter emitter, String eventName, String data) {
        try {
            emitter.send(SseEmitter.event().name(eventName).data(data));
        } catch (IOException ignored) {
            emitter.complete();
        }
    }
}
