package com.fyq.shallowcloudlibrarybackend.websocket.model;

import com.fyq.shallowcloudlibrarybackend.model.vo.UserVO;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * ??????????
 */
@Data
public class PictureEditResponseMessage implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ????
     */
    private String type;

    /**
     * ????
     */
    private String message;

    /**
     * ??????
     */
    private UserVO user;

    /**
     * ????
     */
    private String editAction;

    /**
     * Unsaved edited image data URL.
     */
    private String imageData;

    /**
     * ????????
     */
    private List<UserVO> onlineUsers;

    /**
     * ?????????
     */
    private UserVO editingUser;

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

    public static PictureEditResponseMessage syncStatus(List<UserVO> onlineUsers, UserVO editingUser) {
        PictureEditResponseMessage responseMessage = new PictureEditResponseMessage();
        responseMessage.setType(PictureEditMessageTypeEnum.SYNC_STATUS.getValue());
        responseMessage.setOnlineUsers(onlineUsers);
        responseMessage.setEditingUser(editingUser);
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

    public static PictureEditResponseMessage syncImage(UserVO user, String imageData) {
        PictureEditResponseMessage responseMessage = new PictureEditResponseMessage();
        responseMessage.setType(PictureEditMessageTypeEnum.SYNC_IMAGE.getValue());
        responseMessage.setUser(user);
        responseMessage.setImageData(imageData);
        return responseMessage;
    }
}
