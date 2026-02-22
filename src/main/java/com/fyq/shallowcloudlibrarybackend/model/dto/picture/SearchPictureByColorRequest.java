package com.fyq.shallowcloudlibrarybackend.model.dto.picture;

import java.io.Serializable;
import lombok.Data;

/**
 * 按颜色搜索图片请求
 */
@Data
public class SearchPictureByColorRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 图片主色调
     */
    private String picColor;

    /**
     * 空间 id
     */
    private Long spaceId;
}
