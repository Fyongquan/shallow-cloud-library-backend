package com.fyq.shallowcloudlibrarybackend.model.vo;

import com.fyq.shallowcloudlibrarybackend.model.entity.Space;
import java.io.Serializable;
import java.util.Date;
import java.util.List;
import lombok.Data;
import org.springframework.beans.BeanUtils;

/**
 * 空间视图
 *
 * @author <a href="https://github.com/Fyongquan">FuYongquan</a>
 * @version 1.0.0
 */
@Data
public class SpaceVO implements Serializable {

    private static final long serialVersionUID = -1L;

    private Long id;

    private String spaceName;

    private Integer spaceLevel;

    private Long maxSize;

    private Long maxCount;

    private Long totalSize;

    private Long totalCount;

    private Long userId;

    private Date createTime;

    private Date editTime;

    private Date updateTime;

    private Integer spaceType;

    private UserVO user;

    private List<String> permissionList;

    public static Space voToObj(SpaceVO vo) {
        if (vo == null) {
            return null;
        }
        Space obj = new Space();
        BeanUtils.copyProperties(vo, obj);
        return obj;
    }

    public static SpaceVO objToVo(Space obj) {
        if (obj == null) {
            return null;
        }
        SpaceVO vo = new SpaceVO();
        BeanUtils.copyProperties(obj, vo);
        return vo;
    }
}
