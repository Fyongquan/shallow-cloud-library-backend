package com.fyq.shallowcloudlibrarybackend.api.imagesearch;

import com.fyq.shallowcloudlibrarybackend.api.imagesearch.model.ImageSearchResult;
import com.fyq.shallowcloudlibrarybackend.api.imagesearch.sub.GetImageFirstUrlApi;
import com.fyq.shallowcloudlibrarybackend.api.imagesearch.sub.GetImageListApi;
import com.fyq.shallowcloudlibrarybackend.api.imagesearch.sub.GetImagePageUrlApi;
import java.util.List;

/**
 * 以图搜图门面
 */
public class ImageSearchApiFacade {

    private ImageSearchApiFacade() {
    }

    /**
     * 搜索图片
     *
     * @param imageUrl 图片地址
     * @return 搜索结果
     */
    public static List<ImageSearchResult> searchImage(String imageUrl) {
        String imagePageUrl = GetImagePageUrlApi.getImagePageUrl(imageUrl);
        String imageFirstUrl = GetImageFirstUrlApi.getImageFirstUrl(imagePageUrl);
        return GetImageListApi.getImageList(imageFirstUrl);
    }
}
