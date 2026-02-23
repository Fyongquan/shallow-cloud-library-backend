package com.fyq.shallowcloudlibrarybackend.api.imagesearch.sub;

import cn.hutool.core.util.StrUtil;
import cn.hutool.core.util.URLUtil;
import cn.hutool.http.HttpRequest;
import cn.hutool.http.HttpResponse;
import cn.hutool.http.HttpStatus;
import cn.hutool.json.JSONUtil;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.exception.BusinessException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;

/**
 * 获取以图搜图结果页地址
 */
@Slf4j
public class GetImagePageUrlApi {

    private GetImagePageUrlApi() {
    }

    /**
     * 获取以图搜图结果页地址
     *
     * @param imageUrl 图片地址
     * @return 结果页地址
     */
    public static String getImagePageUrl(String imageUrl) {
        Map<String, Object> formData = new HashMap<>();
        formData.put("image", imageUrl);
        formData.put("tn", "pc");
        formData.put("from", "pc");
        formData.put("image_source", "PC_UPLOAD_URL");
        String url = "https://graph.baidu.com/upload?uptime=" + System.currentTimeMillis();
        try {
            HttpResponse httpResponse = HttpRequest.post(url)
                    .form(formData)
                    .timeout(5000)
                    .execute();
            if (httpResponse.getStatus() != HttpStatus.HTTP_OK) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "以图搜图接口调用失败");
            }
            Map<String, Object> result = JSONUtil.toBean(httpResponse.body(), Map.class);
            if (result == null || !Integer.valueOf(0).equals(result.get("status"))) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "以图搜图接口调用失败");
            }
            Map<String, Object> data = (Map<String, Object>) result.get("data");
            String rawUrl = (String) data.get("url");
            String searchResultUrl = URLUtil.decode(rawUrl, StandardCharsets.UTF_8);
            if (StrUtil.isBlank(searchResultUrl)) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "未获取到结果页地址");
            }
            return searchResultUrl;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("调用以图搜图结果页接口失败", e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "以图搜图失败");
        }
    }
}
