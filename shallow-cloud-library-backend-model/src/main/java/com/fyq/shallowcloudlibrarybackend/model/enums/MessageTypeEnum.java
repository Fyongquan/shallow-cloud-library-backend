package com.fyq.shallowcloudlibrarybackend.model.enums;

import lombok.Getter;

@Getter
public enum MessageTypeEnum {

    LIKE("点赞消息", "like"),
    FAVOR("收藏消息", "favor"),
    COMMENT("评论消息", "comment"),
    SPACE_INVITE("空间邀请消息", "spaceInvite"),
    SYSTEM("系统消息", "system");

    private final String text;

    private final String value;

    MessageTypeEnum(String text, String value) {
        this.text = text;
        this.value = value;
    }

    public static MessageTypeEnum getEnumByValue(String value) {
        if (value == null) {
            return null;
        }
        for (MessageTypeEnum typeEnum : MessageTypeEnum.values()) {
            if (typeEnum.value.equals(value)) {
                return typeEnum;
            }
        }
        return null;
    }
}
