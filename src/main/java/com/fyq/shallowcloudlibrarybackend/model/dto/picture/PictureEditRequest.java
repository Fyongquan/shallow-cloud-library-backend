package com.fyq.shallowcloudlibrarybackend.model.dto.picture;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * PictureEditRequest
 * 图片修改请求（普通用户）
 * @author <a href="https://github.com/Fyongquan">FuYongquan</a>
 * @version 1.0.0
 */
@Data
public class PictureEditRequest implements Serializable {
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

    private Boolean publishToPublic;
}
