package com.fyq.shallowcloudlibrarybackend.model.dto.ai;

import lombok.Data;

import java.io.Serializable;

@Data
public class AiChatSessionDeleteRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private String chatId;
}
