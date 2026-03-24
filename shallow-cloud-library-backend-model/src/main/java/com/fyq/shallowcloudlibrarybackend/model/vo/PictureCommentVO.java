package com.fyq.shallowcloudlibrarybackend.model.vo;

import com.fyq.shallowcloudlibrarybackend.model.entity.PictureComment;
import lombok.Data;
import org.springframework.beans.BeanUtils;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

@Data
public class PictureCommentVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long userId;

    private Long pictureId;

    private Long parentId;

    private Long rootId;

    private Long replyUserId;

    private String content;

    private Long thumbCount;

    private Boolean thumbed;

    private Date createTime;

    private Date updateTime;

    private UserVO user;

    private UserVO replyUser;

    private List<PictureCommentVO> children;

    public static PictureCommentVO objToVo(PictureComment pictureComment) {
        if (pictureComment == null) {
            return null;
        }
        PictureCommentVO pictureCommentVO = new PictureCommentVO();
        BeanUtils.copyProperties(pictureComment, pictureCommentVO);
        return pictureCommentVO;
    }
}
