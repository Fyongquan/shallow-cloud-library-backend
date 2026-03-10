package com.fyq.shallowcloudlibrarybackend.websocket.model;

/**
 * ????????
 */
public enum PictureEditMessageTypeEnum {

    INFO("????", "INFO"),
    ERROR("????", "ERROR"),
    SYNC_STATUS("??????", "SYNC_STATUS"),
    ENTER_EDIT("??????", "ENTER_EDIT"),
    EXIT_EDIT("??????", "EXIT_EDIT"),
    EDIT_ACTION("??????", "EDIT_ACTION");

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
