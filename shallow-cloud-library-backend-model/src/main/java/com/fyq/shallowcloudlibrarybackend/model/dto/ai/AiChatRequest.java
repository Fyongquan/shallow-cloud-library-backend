package com.fyq.shallowcloudlibrarybackend.model.dto.ai;

import lombok.Data;

import java.io.Serializable;

@Data
public class AiChatRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private String chatId;

    private String chatType;

    private String userMessage;
}
