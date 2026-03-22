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

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.Consumer;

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
        JSONArray messages = buildMessages(systemPrompt, chatMessages);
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

    public String doChatStream(String systemPrompt,
                               List<ChatMessage> chatMessages,
                               Consumer<String> onDelta) {
        validateApiKey();
        if (CollUtil.isEmpty(chatMessages)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "聊天消息不能为空");
        }

        JSONObject requestBody = new JSONObject();
        requestBody.set("model", chatModel);
        requestBody.set("stream", true);
        requestBody.set("temperature", 0.6);
        requestBody.set("messages", buildMessages(systemPrompt, chatMessages));

        HttpRequest httpRequest = HttpRequest.post(CHAT_COMPLETION_URL)
                .header("Authorization", "Bearer " + apiKey)
                .header("Content-Type", "application/json")
                .body(JSONUtil.toJsonStr(requestBody))
                .timeout(120000);

        StringBuilder fullAnswer = new StringBuilder();
        try (HttpResponse httpResponse = httpRequest.executeAsync()) {
            if (!httpResponse.isOk()) {
                String body = httpResponse.body();
                log.error("call chat completion stream failed, status={}, body={}", httpResponse.getStatus(), body);
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "AI 助手调用失败");
            }

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(httpResponse.bodyStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (StrUtil.isBlank(line) || !line.startsWith("data:")) {
                        continue;
                    }
                    String payload = StrUtil.trim(line.substring("data:".length()));
                    if (StrUtil.isBlank(payload)) {
                        continue;
                    }
                    if ("[DONE]".equals(payload)) {
                        break;
                    }

                    JSONObject chunkJson = JSONUtil.parseObj(payload);
                    if (chunkJson.containsKey("error")) {
                        JSONObject errorObject = chunkJson.getJSONObject("error");
                        String errorMessage = errorObject == null ? null : errorObject.getStr("message");
                        throw new BusinessException(ErrorCode.OPERATION_ERROR,
                                StrUtil.blankToDefault(errorMessage, "AI 助手调用失败"));
                    }

                    JSONArray choices = chunkJson.getJSONArray("choices");
                    if (CollUtil.isEmpty(choices)) {
                        continue;
                    }
                    JSONObject firstChoice = choices.getJSONObject(0);
                    if (firstChoice == null) {
                        continue;
                    }
                    JSONObject delta = firstChoice.getJSONObject("delta");
                    String deltaContent = delta == null ? null : delta.getStr("content");
                    if (StrUtil.isBlank(deltaContent)) {
                        continue;
                    }
                    fullAnswer.append(deltaContent);
                    if (onDelta != null) {
                        onDelta.accept(deltaContent);
                    }
                }
            } catch (IOException e) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "AI 流式读取失败");
            }
        }

        String answer = fullAnswer.toString().trim();
        if (StrUtil.isBlank(answer)) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "AI 助手返回为空");
        }
        return answer;
    }

    private JSONArray buildMessages(String systemPrompt, List<ChatMessage> chatMessages) {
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
        return messages;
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
