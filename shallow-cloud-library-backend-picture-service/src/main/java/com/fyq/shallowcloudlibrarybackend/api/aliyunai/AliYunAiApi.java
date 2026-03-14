package com.fyq.shallowcloudlibrarybackend.api.aliyunai;

import cn.hutool.core.util.StrUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.json.JSONUtil;
import com.fyq.shallowcloudlibrarybackend.api.aliyunai.model.CreateOutPaintingTaskRequest;
import com.fyq.shallowcloudlibrarybackend.api.aliyunai.model.CreateOutPaintingTaskResponse;
import com.fyq.shallowcloudlibrarybackend.api.aliyunai.model.GetOutPaintingTaskResponse;
import com.fyq.shallowcloudlibrarybackend.api.aliyunai.model.GetText2ImageTaskResponse;
import com.fyq.shallowcloudlibrarybackend.api.aliyunai.model.Text2ImageTaskRequest;
import com.fyq.shallowcloudlibrarybackend.api.aliyunai.model.Text2ImageTaskResponse;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * 阿里云 AI 扩图接口封装
 */
@Slf4j
@Component
public class AliYunAiApi {

    public static final String CREATE_OUT_PAINTING_TASK_URL =
            "https://dashscope.aliyuncs.com/api/v1/services/aigc/image2image/out-painting";

    public static final String GET_OUT_PAINTING_TASK_URL =
            "https://dashscope.aliyuncs.com/api/v1/tasks/%s";

    public static final String CREATE_TEXT_TO_IMAGE_TASK_URL =
            "https://dashscope.aliyuncs.com/api/v1/services/aigc/text2image/image-synthesis";

    public static final String GET_TEXT_TO_IMAGE_TASK_URL =
            "https://dashscope.aliyuncs.com/api/v1/tasks/%s";

    @Value("${aliYunAi.apiKey:}")
    private String apiKey;

    public CreateOutPaintingTaskResponse createOutPaintingTask(CreateOutPaintingTaskRequest request) {
        if (request == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "扩图参数不能为空");
        }
        validateApiKey();
        HttpRequest httpRequest = HttpRequest.post(CREATE_OUT_PAINTING_TASK_URL)
                .header("Authorization", "Bearer " + apiKey)
                .header("X-DashScope-Async", "enable")
                .header("Content-Type", "application/json")
                .body(JSONUtil.toJsonStr(request));
        try (HttpResponse httpResponse = httpRequest.execute()) {
            if (!httpResponse.isOk()) {
                log.error("create out painting task failed: {}", httpResponse.body());
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "AI 扩图任务创建失败");
            }
            CreateOutPaintingTaskResponse response =
                    JSONUtil.toBean(httpResponse.body(), CreateOutPaintingTaskResponse.class);
            if (StrUtil.isNotBlank(response.getCode())) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR,
                        "AI 扩图任务创建失败，" + response.getMessage());
            }
            return response;
        }
    }

    public GetOutPaintingTaskResponse getOutPaintingTask(String taskId) {
        if (StrUtil.isBlank(taskId)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "任务 id 不能为空");
        }
        validateApiKey();
        String url = String.format(GET_OUT_PAINTING_TASK_URL, taskId);
        try (HttpResponse httpResponse = HttpRequest.get(url)
                .header("Authorization", "Bearer " + apiKey)
                .execute()) {
            if (!httpResponse.isOk()) {
                log.error("get out painting task failed: {}", httpResponse.body());
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "AI 扩图任务查询失败");
            }
            return JSONUtil.toBean(httpResponse.body(), GetOutPaintingTaskResponse.class);
        }
    }

    private void validateApiKey() {
        if (StrUtil.isBlank(apiKey)) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "未配置阿里云 AI Key");
        }
    }
    public Text2ImageTaskResponse createText2ImageTask(Text2ImageTaskRequest request) {
        if (request == null || request.getInput() == null || StrUtil.isBlank(request.getInput().getPrompt())) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "AI 文生图参数不能为空");
        }
        validateApiKey();
        HttpRequest httpRequest = HttpRequest.post(CREATE_TEXT_TO_IMAGE_TASK_URL)
                .header("Authorization", "Bearer " + apiKey)
                .header("X-DashScope-Async", "enable")
                .header("Content-Type", "application/json")
                .body(JSONUtil.toJsonStr(request));
        try (HttpResponse httpResponse = httpRequest.execute()) {
            if (!httpResponse.isOk()) {
                log.error("create text to image task failed: {}", httpResponse.body());
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "AI 文生图任务创建失败");
            }
            Text2ImageTaskResponse response = JSONUtil.toBean(httpResponse.body(), Text2ImageTaskResponse.class);
            if (StrUtil.isNotBlank(response.getCode())) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR,
                        "AI 文生图任务创建失败：" + response.getMessage());
            }
            return response;
        }
    }

    public GetText2ImageTaskResponse getText2ImageTask(String taskId) {
        if (StrUtil.isBlank(taskId)) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "任务 id 不能为空");
        }
        validateApiKey();
        String url = String.format(GET_TEXT_TO_IMAGE_TASK_URL, taskId);
        try (HttpResponse httpResponse = HttpRequest.get(url)
                .header("Authorization", "Bearer " + apiKey)
                .execute()) {
            if (!httpResponse.isOk()) {
                log.error("get text to image task failed: {}", httpResponse.body());
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "AI 文生图任务查询失败");
            }
            return JSONUtil.toBean(httpResponse.body(), GetText2ImageTaskResponse.class);
        }
    }
}
