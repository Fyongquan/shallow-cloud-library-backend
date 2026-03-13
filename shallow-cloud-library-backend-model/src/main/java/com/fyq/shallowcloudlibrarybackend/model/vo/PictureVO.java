package com.fyq.shallowcloudlibrarybackend.model.vo;

import cn.hutool.json.JSONUtil;
import com.fyq.shallowcloudlibrarybackend.model.entity.Picture;
import lombok.Data;
import org.springframework.beans.BeanUtils;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * PictureVO
 *
 * @author <a href="https://github.com/Fyongquan">FuYongquan</a>
 * @version 1.0.0
 */
@Data
public class PictureVO implements Serializable {
    private static final long serialVersionUID = -1L;

    // id
    private Long id;

    // 图片地址
    private String url;

    private String thumbnailUrl;

    // 图片名称
    private String name;

    // 图片简介
    private String introduction;

    // 图片标签
    private List<String> tags;

    // 图片分类
    private String category;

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

    private String picColor;

    private List<String> picColorPalette;

    // 用户id
    private Long userId;

    private Long spaceId;

    private Integer reviewStatus;

    private Boolean publishToPublic;

    private Boolean publicVisible;

    // 创建时间
    private Date createTime;

    // 修改时间
    private Date updateTime;

    // 编辑时间
    private Date editTime;

    // 用户
    private UserVO user;

    private List<String> permissionList = new ArrayList<>();

    /**
     * 封装类转对象
     */
    public static Picture voToObj(PictureVO vo) {
        if (vo == null) {
            return null;
        }
        Picture obj = new Picture();
        BeanUtils.copyProperties(vo, obj);
        // 类型转换
        obj.setTags(JSONUtil.toJsonStr(vo.getTags()));
        if (vo.getPublishToPublic() != null) {
            obj.setPublishToPublic(Boolean.TRUE.equals(vo.getPublishToPublic()) ? 1 : 0);
        }
        obj.setPicColorPalette(JSONUtil.toJsonStr(vo.getPicColorPalette()));
        return obj;
    }

    /**
     * 对象转封装类
     *
     */
    public static PictureVO objToVo(Picture obj) {
        if (obj == null) {
            return null;
        }
        PictureVO vo = new PictureVO();
        BeanUtils.copyProperties(obj, vo);
        // 类型转换
        vo.setTags(JSONUtil.toList(obj.getTags(), String.class));
        vo.setPublishToPublic((obj.getPublishToPublic() != null && obj.getPublishToPublic() == 1)
                || obj.getSpaceId() == null);
        vo.setPublicVisible(Boolean.TRUE.equals(vo.getPublishToPublic())
                && obj.getReviewStatus() != null
                && obj.getReviewStatus() == 1);
        if (JSONUtil.isTypeJSON(obj.getPicColorPalette())) {
            vo.setPicColorPalette(JSONUtil.toList(obj.getPicColorPalette(), String.class));
        } else if (obj.getPicColor() != null) {
            vo.setPicColorPalette(List.of(obj.getPicColor()));
        }
        return vo;
    }
}
