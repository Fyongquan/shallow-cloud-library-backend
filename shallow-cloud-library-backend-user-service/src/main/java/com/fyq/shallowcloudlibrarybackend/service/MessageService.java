package com.fyq.shallowcloudlibrarybackend.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.UserMessageAddRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.UserMessageQueryRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.user.UserMessageReadAllRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.Message;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.vo.MessageVO;

public interface MessageService extends IService<Message> {

    Page<MessageVO> listMessageVOByPage(UserMessageQueryRequest queryRequest, User loginUser);

    boolean readMessage(Long id, User loginUser);

    boolean readAll(UserMessageReadAllRequest readAllRequest, User loginUser);

    long countUnread(User loginUser);

    void addMessage(UserMessageAddRequest addRequest);

    Message getMessageByUser(Long id, Long userId);

    boolean markReadByUser(Long id, Long userId);
}
