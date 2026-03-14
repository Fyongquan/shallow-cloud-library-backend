package com.fyq.shallowcloudlibrarybackend.model.vo;

import lombok.Data;

import java.util.List;

/**
 * @author: FuYongquan
 * @description:图片标签分类列表视图
 * @date: 2025-10-16 23:51
 * @version: 1.0
 */
@Data
public class PictureTagCategory {

    /**
     * 标签列表
     */
    private List<String> tagList;

    /**
     * 分类列表
     */
    private List<String> categoryList;
}
