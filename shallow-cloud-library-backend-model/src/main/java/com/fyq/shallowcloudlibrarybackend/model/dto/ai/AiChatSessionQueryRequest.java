package com.fyq.shallowcloudlibrarybackend.model.dto.ai;

import com.fyq.shallowcloudlibrarybackend.common.PageRequest;
import lombok.Data;

import java.io.Serializable;

@Data
public class AiChatSessionQueryRequest extends PageRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private String chatType;
}
