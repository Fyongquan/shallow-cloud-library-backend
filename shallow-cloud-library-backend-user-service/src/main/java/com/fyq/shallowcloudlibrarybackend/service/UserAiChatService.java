package com.fyq.shallowcloudlibrarybackend.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fyq.shallowcloudlibrarybackend.model.dto.ai.AiChatMessageQueryRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.ai.AiChatRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.ai.AiChatSessionDeleteRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.ai.AiChatSessionPinRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.ai.AiChatSessionQueryRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.ai.AiChatSessionRenameRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.vo.ai.AiChatMessageVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.ai.AiChatSessionVO;

import java.util.function.Consumer;

public interface UserAiChatService {

    String getNewChatId(String chatType, User loginUser);

    String doChat(AiChatRequest chatRequest, User loginUser);

    String doChatStream(AiChatRequest chatRequest, User loginUser, Consumer<String> onDelta);

    Page<AiChatSessionVO> listMyChatSessionByPage(AiChatSessionQueryRequest queryRequest, User loginUser);

    Page<AiChatMessageVO> listChatMessageByPage(AiChatMessageQueryRequest queryRequest, User loginUser);

    boolean renameSession(AiChatSessionRenameRequest renameRequest, User loginUser);

    boolean pinSession(AiChatSessionPinRequest pinRequest, User loginUser);

    boolean deleteSession(AiChatSessionDeleteRequest deleteRequest, User loginUser);
}
