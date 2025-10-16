package com.fyq.shallowcloudlibrarybackend.model.dto.picture;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * PictureUpdateRequest
 * 图片更新请求（管理员
 * @author <a href="https://github.com/Fyongquan">FuYongquan</a>
 * @version 1.0.0
 */
@Data
public class PictureUpdateRequest implements Serializable {
    private static final long serialVersionUID = 1L;

    // 图片id
    private Long id;

    // 图片名称
    private String name;

    // 图片简介
    private String introduction;

    // 图片分类
    private String category;

    // 图片标签
    private List<String> tags;
}