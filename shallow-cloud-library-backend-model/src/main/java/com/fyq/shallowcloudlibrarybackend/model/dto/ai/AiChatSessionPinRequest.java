package com.fyq.shallowcloudlibrarybackend.model.dto.ai;

import lombok.Data;

import java.io.Serializable;

@Data
public class AiChatSessionPinRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private String chatId;

    private Integer isPinned;
}
