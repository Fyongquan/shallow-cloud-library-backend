package com.fyq.shallowcloudlibrarybackend.model.enums;

import lombok.Getter;

@Getter
public enum AiChatTypeEnum {

    CS("客服助手", "CS"),
    DRAW("绘画助手", "DRAW");

    private final String text;

    private final String value;

    AiChatTypeEnum(String text, String value) {
        this.text = text;
        this.value = value;
    }

    public static AiChatTypeEnum getEnumByValue(String value) {
        if (value == null) {
            return null;
        }
        for (AiChatTypeEnum typeEnum : AiChatTypeEnum.values()) {
            if (typeEnum.value.equalsIgnoreCase(value)) {
                return typeEnum;
            }
        }
        return null;
    }
}
