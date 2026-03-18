package com.fyq.shallowcloudlibrarybackend.api.aliyunai;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.exception.BusinessException;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class AliYunAiChatApi {

    private static final String CHAT_COMPLETION_URL =
            "https://dashscope.aliyuncs.com/compatible-mode/v1/chat/completions";

    @Value("${aliYunAi.apiKey:}")
    private String apiKey;

    @Value("${aliYunAi.chatModel:qwen-plus}")
    private String chatModel;

    public String doChat(String systemPrompt, List<ChatMessage> chatMessages) {
        validateApiKey();
        if (CollUtil.isEmpty(chatMessages)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "聊天消息不能为空");
        }

        JSONObject requestBody = new JSONObject();
        requestBody.set("model", chatModel);
        JSONArray messages = new JSONArray();
        if (StrUtil.isNotBlank(systemPrompt)) {
            messages.add(new JSONObject().set("role", "system").set("content", systemPrompt));
        }
        for (ChatMessage chatMessage : chatMessages) {
            if (chatMessage == null || StrUtil.isBlank(chatMessage.getContent())) {
                continue;
            }
            String role = StrUtil.blankToDefault(chatMessage.getRole(), "user");
            messages.add(new JSONObject().set("role", role).set("content", chatMessage.getContent()));
        }
        requestBody.set("messages", messages);
        requestBody.set("temperature", 0.6);

        HttpRequest httpRequest = HttpRequest.post(CHAT_COMPLETION_URL)
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .body(JSONUtil.toJsonStr(requestBody));

        try (HttpResponse httpResponse = httpRequest.execute()) {
            String body = httpResponse.body();
            if (!httpResponse.isOk()) {
                log.error("call chat completion failed, status={}, body={}", httpResponse.getStatus(), body);
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "AI 助手调用失败");
            }

            JSONObject responseJson = JSONUtil.parseObj(body);
            if (responseJson.containsKey("error")) {
                JSONObject errorObject = responseJson.getJSONObject("error");
                String errorMessage = errorObject == null ? null : errorObject.getStr("message");
                throw new BusinessException(ErrorCode.OPERATION_ERROR,
                        StrUtil.blankToDefault(errorMessage, "AI 助手调用失败"));
            }

            JSONArray choices = responseJson.getJSONArray("choices");
            if (CollUtil.isEmpty(choices)) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "AI 助手返回为空");
            }
            JSONObject firstChoice = choices.getJSONObject(0);
            JSONObject messageObject = firstChoice == null ? null : firstChoice.getJSONObject("message");
            String content = messageObject == null ? null : messageObject.getStr("content");
            if (StrUtil.isBlank(content)) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "AI 助手返回为空");
            }
            return content.trim();
        }
    }

    private void validateApiKey() {
        if (StrUtil.isBlank(apiKey)) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "未配置阿里云 AI Key");
        }
    }

    @Data
    public static class ChatMessage {
        private String role;
        private String content;

        public ChatMessage() {
        }

        public ChatMessage(String role, String content) {
            this.role = role;
            this.content = content;
        }
    }
}
