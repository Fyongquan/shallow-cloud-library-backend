package com.fyq.shallowcloudlibrarybackend.model.vo.ai;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@Data
public class AiChatSessionVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private String chatId;

    private String chatType;

    private String title;

    private String previewContent;

    private Date lastChatTime;

    private Integer isPinned;
}
