package com.fyq.shallowcloudlibrarybackend.websocket.model;

/**
 * ????????
 */
public enum PictureEditMessageTypeEnum {

    INFO("普通提示", "INFO"),
    ERROR("错误提示", "ERROR"),
    SYNC_STATUS("同步在线成员和当前编辑人", "SYNC_STATUS"),
    ENTER_EDIT("进入编辑", "ENTER_EDIT"),
    EXIT_EDIT("退出编辑", "EXIT_EDIT"),
    EDIT_ACTION("同步编辑动作", "EDIT_ACTION"),
    SYNC_IMAGE("同步编辑状态", "SYNC_IMAGE");

    private final String text;

    private final String value;

    PictureEditMessageTypeEnum(String text, String value) {
        this.text = text;
        this.value = value;
    }

    public String getText() {
        return text;
    }

    public String getValue() {
        return value;
    }
}
