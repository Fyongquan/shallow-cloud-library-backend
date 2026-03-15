package com.fyq.shallowcloudlibrarybackend.model.vo;

import com.fyq.shallowcloudlibrarybackend.model.entity.PictureComment;
import lombok.Data;
import org.springframework.beans.BeanUtils;

import java.io.Serializable;
import java.util.Date;

@Data
public class PictureCommentVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long userId;

    private Long pictureId;

    private String content;

    private Date createTime;

    private UserVO user;

    public static PictureCommentVO objToVo(PictureComment pictureComment) {
        if (pictureComment == null) {
            return null;
        }
        PictureCommentVO pictureCommentVO = new PictureCommentVO();
        BeanUtils.copyProperties(pictureComment, pictureCommentVO);
        return pictureCommentVO;
    }
}
