package com.fyq.shallowcloudlibrarybackend.model.vo.ai;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

@Data
public class AiChatMessageVO implements Serializable {

    private static final long serialVersionUID = 1L;

    private Long id;

    private String chatId;

    private String chatType;

    private String roleType;

    private String content;

    private Date createTime;
}
