package com.fyq.shallowcloudlibrarybackend.model.vo;

import com.fyq.shallowcloudlibrarybackend.model.entity.SpaceUser;
import java.io.Serializable;
import java.util.Date;
import lombok.Data;
import org.springframework.beans.BeanUtils;

/**
 * 空间成员视图
 */
@Data
public class SpaceUserVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long spaceId;

    private Long userId;

    private String spaceRole;

    private Date createTime;

    private Date updateTime;

    private UserVO user;

    private SpaceVO space;

    public static SpaceUserVO objToVo(SpaceUser spaceUser) {
        if (spaceUser == null) {
            return null;
        }
        SpaceUserVO spaceUserVO = new SpaceUserVO();
        BeanUtils.copyProperties(spaceUser, spaceUserVO);
        return spaceUserVO;
    }
}
