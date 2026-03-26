package com.fyq.shallowcloudlibrarybackend.model.dto.picture;

import com.fyq.shallowcloudlibrarybackend.common.PageRequest;
import java.util.Date;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * PictureQueryRequest
 * 图片查询请求（支持分页查询）
 * @author <a href="https://github.com/Fyongquan">FuYongquan</a>
 * @version 1.0.0
 */
@Data
public class PictureQueryRequest extends PageRequest implements Serializable {
    private static final long serialVersionUID = -1L;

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

    // 图片大小
    private Long picSize;

    // 图片宽度
    private Integer picWidth;

    // 图片高度
    private Integer picHeight;

    // 图片比例
    private Double picScale;

    // 图片格式
    private String picFormat;

    // 鍥剧墖棰滆壊
    private String picColor;

    // 图片搜索文本（同时搜索名称、简介等）
    private String searchText;

    // 用户 id
    private Long userId;

    private Integer reviewStatus;

    private String reviewMessage;

    private Long reviewerId;

    private Date reviewTime;

    private Long spaceId;

    // 鍏叡鍥惧簱涓嬫寜绌洪棿 id 绛涢€?
    private Long searchSpaceId;

    private Boolean nullSpaceId;

    private Boolean publishToPublic;

    private Boolean publicVisibleOnly;

    /**
     * 是否仅查看当前登录用户已收藏的图片
     */
    private Boolean favorOnly;

    /**
     * 收藏筛选对应的用户 id（由后端根据登录态填充）
     */
    private Long favorUserId;

    private Date startEditTime;

    private Date endEditTime;
}
