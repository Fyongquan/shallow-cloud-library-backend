package com.fyq.shallowcloudlibrarybackend.websocket.model;

import com.fyq.shallowcloudlibrarybackend.model.vo.UserVO;
import lombok.Data;

import java.io.Serializable;

/**
 * 图片协同编辑响应消息
 */
@Data
public class PictureEditResponseMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 消息类型
     */
    private String type;

    /**
     * 消息内容
     */
    private String message;

    /**
     * 当前关联用户
     */
    private UserVO user;

    /**
     * 编辑动作
     */
    private String editAction;

    public static PictureEditResponseMessage info(UserVO user, String message) {
        PictureEditResponseMessage responseMessage = new PictureEditResponseMessage();
        responseMessage.setType(PictureEditMessageTypeEnum.INFO.getValue());
        responseMessage.setUser(user);
        responseMessage.setMessage(message);
        return responseMessage;
    }

    public static PictureEditResponseMessage error(String message) {
        PictureEditResponseMessage responseMessage = new PictureEditResponseMessage();
        responseMessage.setType(PictureEditMessageTypeEnum.ERROR.getValue());
        responseMessage.setMessage(message);
        return responseMessage;
    }

    public static PictureEditResponseMessage enterEdit(UserVO user, String message) {
        PictureEditResponseMessage responseMessage = new PictureEditResponseMessage();
        responseMessage.setType(PictureEditMessageTypeEnum.ENTER_EDIT.getValue());
        responseMessage.setUser(user);
        responseMessage.setMessage(message);
        return responseMessage;
    }

    public static PictureEditResponseMessage exitEdit(UserVO user, String message) {
        PictureEditResponseMessage responseMessage = new PictureEditResponseMessage();
        responseMessage.setType(PictureEditMessageTypeEnum.EXIT_EDIT.getValue());
        responseMessage.setUser(user);
        responseMessage.setMessage(message);
        return responseMessage;
    }

    public static PictureEditResponseMessage editAction(UserVO user, String message, String editAction) {
        PictureEditResponseMessage responseMessage = new PictureEditResponseMessage();
        responseMessage.setType(PictureEditMessageTypeEnum.EDIT_ACTION.getValue());
        responseMessage.setUser(user);
        responseMessage.setMessage(message);
        responseMessage.setEditAction(editAction);
        return responseMessage;
    }
}
