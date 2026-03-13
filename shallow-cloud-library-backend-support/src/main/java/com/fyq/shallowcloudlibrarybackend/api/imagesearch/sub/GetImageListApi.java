package com.fyq.shallowcloudlibrarybackend.api.imagesearch.sub;

import cn.hutool.http.HttpResponse;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONArray;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.fyq.shallowcloudlibrarybackend.api.imagesearch.model.ImageSearchResult;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.exception.BusinessException;
import java.util.List;
import lombok.extern.slf4j.Slf4j;

/**
 * 获取图片列表
 */
@Slf4j
public class GetImageListApi {

    private GetImageListApi() {
    }

    /**
     * 获取图片列表
     *
     * @param url 图片列表接口地址
     * @return 搜索结果列表
     */
    public static List<ImageSearchResult> getImageList(String url) {
        try {
            HttpResponse response = HttpUtil.createGet(url).execute();
            if (response.getStatus() != 200) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "获取图片列表失败");
            }
            return processResponse(response.body());
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            log.error("获取图片列表失败", e);
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "获取图片列表失败");
        }
    }

    private static List<ImageSearchResult> processResponse(String responseBody) {
        JSONObject jsonObject = new JSONObject(responseBody);
        if (!jsonObject.containsKey("data")) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "未获取到图片列表");
        }
        JSONObject data = jsonObject.getJSONObject("data");
        if (!data.containsKey("list")) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "未获取到图片列表");
        }
        JSONArray list = data.getJSONArray("list");
        return JSONUtil.toList(list, ImageSearchResult.class);
    }
}
