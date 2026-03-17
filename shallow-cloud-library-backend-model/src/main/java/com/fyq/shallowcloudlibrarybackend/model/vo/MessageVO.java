package com.fyq.shallowcloudlibrarybackend.model.vo;

import com.fyq.shallowcloudlibrarybackend.model.entity.Message;
import lombok.Data;
import org.springframework.beans.BeanUtils;

import java.io.Serializable;
import java.util.Date;

@Data
public class MessageVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private Long userId;

    private String content;

    private String messageType;

    private Integer messageState;

    private Long senderId;

    private Long pictureId;

    private Long commentId;

    private Date createTime;

    private UserVO sender;

    public static MessageVO objToVo(Message message) {
        if (message == null) {
            return null;
        }
        MessageVO messageVO = new MessageVO();
        BeanUtils.copyProperties(message, messageVO);
        return messageVO;
    }
}
