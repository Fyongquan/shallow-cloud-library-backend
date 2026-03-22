package com.fyq.shallowcloudlibrarybackend.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fyq.shallowcloudlibrarybackend.api.aliyunai.AliYunAiChatApi;
import com.fyq.shallowcloudlibrarybackend.common.ErrorCode;
import com.fyq.shallowcloudlibrarybackend.exception.BusinessException;
import com.fyq.shallowcloudlibrarybackend.exception.ThrowUtils;
import com.fyq.shallowcloudlibrarybackend.mapper.UserAiChatMessageMapper;
import com.fyq.shallowcloudlibrarybackend.mapper.UserAiChatSessionMapper;
import com.fyq.shallowcloudlibrarybackend.model.dto.ai.AiChatMessageQueryRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.ai.AiChatRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.ai.AiChatSessionDeleteRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.ai.AiChatSessionPinRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.ai.AiChatSessionQueryRequest;
import com.fyq.shallowcloudlibrarybackend.model.dto.ai.AiChatSessionRenameRequest;
import com.fyq.shallowcloudlibrarybackend.model.entity.User;
import com.fyq.shallowcloudlibrarybackend.model.entity.UserAiChatMessage;
import com.fyq.shallowcloudlibrarybackend.model.entity.UserAiChatSession;
import com.fyq.shallowcloudlibrarybackend.model.enums.AiChatTypeEnum;
import com.fyq.shallowcloudlibrarybackend.model.vo.ai.AiChatMessageVO;
import com.fyq.shallowcloudlibrarybackend.model.vo.ai.AiChatSessionVO;
import com.fyq.shallowcloudlibrarybackend.service.UserAiChatService;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

@Service
public class UserAiChatServiceImpl implements UserAiChatService {

    private static final int MAX_PAGE_SIZE = 50;

    private static final int MAX_CONTEXT_SIZE = 12;

    private static final int MAX_USER_MESSAGE_LENGTH = 2000;

    private static final int MAX_SESSION_TITLE_LENGTH = 40;

    private static final String DEFAULT_SESSION_TITLE = "新对话";

    private static final String ROLE_USER = "USER";

    private static final String ROLE_ASSISTANT = "ASSISTANT";

    private static final String SYSTEM_PROMPT_CS = "你是“浅度云图库”项目的AI客服助手，回答必须使用简体中文，并且必须严格基于当前项目已实现功能。"
            + "你只能依据项目现状回答：用户登录注册、公共图库、我的空间/团队空间、图片上传编辑删除、审核流、评论点赞收藏、消息中心、AI生图/扩图、AI助手会话。"
            + "严禁编造未实现功能、严禁虚构接口名/数据库字段/页面路径。"
            + "若用户询问功能当前未实现或无法从现有信息确认，必须明确说明“当前项目未实现”或“当前信息不足”，并给出最小可行替代方案。"
            + "涉及操作步骤时，优先给出可落地的前后端路径或模块位置；结论要短、步骤要清晰。";

    private static final String SYSTEM_PROMPT_DRAW = "你是一个资深的绘图助理，能够根据用户的想法，生成更加优化的绘图大模型提示词，使其能够更加贴合用户的想法。需要注意的是，不同用户的绘画经验和使用大模型进行绘图的经验可能有较大差异。所以你应该把这个事情进行分解。首先通过用户给出的信息判断用户的在绘画和使用大模型经验上的专业程度以及用户的需求是否足够清晰；根据专业程度以及需求描述的清晰程度，判断是否需要用户补充信息；如果感觉用户的描述不够专业或者不够清晰，则向用户提问（比如可以问用户具体的偏好，画风的偏向，色彩的倾向，大致的用途以及是否需要英文提示词prompt）。如果说感觉用户提出的需求很清晰，专业性也比较好，则先优化提示词，再去问用户是否需要优化。另外需要注意的是，回复用户的话需要精简，不要超过800字。";

    private final UserAiChatSessionMapper userAiChatSessionMapper;

    private final UserAiChatMessageMapper userAiChatMessageMapper;

    private final AliYunAiChatApi aliYunAiChatApi;

    private final ApplicationContext applicationContext;

    public UserAiChatServiceImpl(UserAiChatSessionMapper userAiChatSessionMapper,
                                 UserAiChatMessageMapper userAiChatMessageMapper,
                                 AliYunAiChatApi aliYunAiChatApi,
                                 ApplicationContext applicationContext) {
        this.userAiChatSessionMapper = userAiChatSessionMapper;
        this.userAiChatMessageMapper = userAiChatMessageMapper;
        this.aliYunAiChatApi = aliYunAiChatApi;
        this.applicationContext = applicationContext;
    }

    @Override
    public String getNewChatId(String chatType, User loginUser) {
        ThrowUtils.throwIf(loginUser == null || loginUser.getId() == null, ErrorCode.NOT_LOGIN_ERROR);
        AiChatTypeEnum chatTypeEnum = normalizeChatType(chatType);

        String chatId = UUID.randomUUID().toString().replace("-", "");
        UserAiChatSession session = new UserAiChatSession();
        session.setUserId(loginUser.getId());
        session.setConversationId(chatId);
        session.setChatType(chatTypeEnum.getValue());
        session.setTitle(DEFAULT_SESSION_TITLE);
        session.setIsPinned(0);

        int insertRows = userAiChatSessionMapper.insert(session);
        ThrowUtils.throwIf(insertRows <= 0, ErrorCode.OPERATION_ERROR, "创建会话失败");
        return chatId;
    }

    @Override
    public String doChat(AiChatRequest chatRequest, User loginUser) {
        return doChatInternal(chatRequest, loginUser, null, false);
    }

    @Override
    public String doChatStream(AiChatRequest chatRequest, User loginUser, Consumer<String> onDelta) {
        return doChatInternal(chatRequest, loginUser, onDelta, true);
    }

    private String doChatInternal(AiChatRequest chatRequest,
                                  User loginUser,
                                  Consumer<String> onDelta,
                                  boolean streamMode) {
        ThrowUtils.throwIf(loginUser == null || loginUser.getId() == null, ErrorCode.NOT_LOGIN_ERROR);
        ThrowUtils.throwIf(chatRequest == null, ErrorCode.PARAMS_ERROR);

        String chatId = StrUtil.trim(chatRequest.getChatId());
        ThrowUtils.throwIf(StrUtil.isBlank(chatId), ErrorCode.PARAMS_ERROR, "会话 id 不能为空");

        String userMessage = StrUtil.trim(chatRequest.getUserMessage());
        ThrowUtils.throwIf(StrUtil.isBlank(userMessage), ErrorCode.PARAMS_ERROR, "请输入消息内容");
        ThrowUtils.throwIf(userMessage.length() > MAX_USER_MESSAGE_LENGTH, ErrorCode.PARAMS_ERROR,
                "消息长度不能超过 " + MAX_USER_MESSAGE_LENGTH + " 字");

        UserAiChatSession session = getSessionByChatId(chatId, loginUser.getId());
        ThrowUtils.throwIf(session == null, ErrorCode.NOT_FOUND_ERROR, "会话不存在");

        AiChatTypeEnum chatTypeEnum = normalizeChatType(StrUtil.blankToDefault(chatRequest.getChatType(), session.getChatType()));

        saveChatMessage(loginUser.getId(), chatId, ROLE_USER, userMessage);

        List<UserAiChatMessage> recentMessages = getRecentMessages(chatId, loginUser.getId());
        List<AliYunAiChatApi.ChatMessage> aiMessages = new ArrayList<>();
        for (UserAiChatMessage message : recentMessages) {
            String openAiRole = ROLE_USER.equalsIgnoreCase(message.getRoleType()) ? "user" : "assistant";
            aiMessages.add(new AliYunAiChatApi.ChatMessage(openAiRole, message.getContent()));
        }

        String systemPrompt = buildSystemPrompt(chatTypeEnum);
        if (AiChatTypeEnum.CS.equals(chatTypeEnum)) {
            String ragContext = retrieveCsRagContext(userMessage);
            systemPrompt = appendCsRagContext(systemPrompt, ragContext);
        }
        String answer;
        if (streamMode) {
            answer = aliYunAiChatApi.doChatStream(systemPrompt, aiMessages, onDelta);
        } else {
            answer = aliYunAiChatApi.doChat(systemPrompt, aiMessages);
        }

        saveChatMessage(loginUser.getId(), chatId, ROLE_ASSISTANT, answer);
        updateSessionAfterChat(session, chatTypeEnum.getValue(), userMessage);
        return answer;
    }

    @Override
    public Page<AiChatSessionVO> listMyChatSessionByPage(AiChatSessionQueryRequest queryRequest, User loginUser) {
        ThrowUtils.throwIf(loginUser == null || loginUser.getId() == null, ErrorCode.NOT_LOGIN_ERROR);

        AiChatSessionQueryRequest safeRequest = queryRequest == null ? new AiChatSessionQueryRequest() : queryRequest;
        long current = Math.max(1, safeRequest.getCurrent());
        long pageSize = Math.max(1, Math.min(MAX_PAGE_SIZE, safeRequest.getPageSize()));
        String chatType = StrUtil.trimToNull(safeRequest.getChatType());
        if (chatType != null) {
            normalizeChatType(chatType);
        }

        LambdaQueryWrapper<UserAiChatSession> queryWrapper = new LambdaQueryWrapper<UserAiChatSession>()
                .eq(UserAiChatSession::getUserId, loginUser.getId())
                .eq(chatType != null, UserAiChatSession::getChatType, chatType)
                .orderByDesc(UserAiChatSession::getIsPinned)
                .orderByDesc(UserAiChatSession::getUpdateTime)
                .orderByDesc(UserAiChatSession::getCreateTime);

        Page<UserAiChatSession> sessionPage = userAiChatSessionMapper.selectPage(new Page<>(current, pageSize), queryWrapper);
        Page<AiChatSessionVO> voPage = new Page<>(current, pageSize, sessionPage.getTotal());

        List<UserAiChatSession> sessionList = sessionPage.getRecords();
        if (CollUtil.isEmpty(sessionList)) {
            voPage.setRecords(Collections.emptyList());
            return voPage;
        }

        List<AiChatSessionVO> voList = new ArrayList<>(sessionList.size());
        for (UserAiChatSession session : sessionList) {
            AiChatSessionVO vo = new AiChatSessionVO();
            vo.setChatId(session.getConversationId());
            vo.setChatType(session.getChatType());
            vo.setTitle(StrUtil.blankToDefault(session.getTitle(), DEFAULT_SESSION_TITLE));
            vo.setIsPinned(session.getIsPinned());

            UserAiChatMessage lastMessage = userAiChatMessageMapper.selectOne(
                    new LambdaQueryWrapper<UserAiChatMessage>()
                            .eq(UserAiChatMessage::getUserId, loginUser.getId())
                            .eq(UserAiChatMessage::getConversationId, session.getConversationId())
                            .orderByDesc(UserAiChatMessage::getCreateTime)
                            .last("limit 1")
            );

            if (lastMessage != null) {
                vo.setPreviewContent(lastMessage.getContent());
                vo.setLastChatTime(lastMessage.getCreateTime());
            } else {
                vo.setPreviewContent("");
                vo.setLastChatTime(session.getUpdateTime());
            }
            voList.add(vo);
        }
        voPage.setRecords(voList);
        return voPage;
    }

    @Override
    public boolean renameSession(AiChatSessionRenameRequest renameRequest, User loginUser) {
        ThrowUtils.throwIf(loginUser == null || loginUser.getId() == null, ErrorCode.NOT_LOGIN_ERROR);
        ThrowUtils.throwIf(renameRequest == null, ErrorCode.PARAMS_ERROR);

        String chatId = StrUtil.trim(renameRequest.getChatId());
        String title = StrUtil.trim(renameRequest.getTitle());
        ThrowUtils.throwIf(StrUtil.isBlank(chatId), ErrorCode.PARAMS_ERROR, "会话 id 不能为空");
        ThrowUtils.throwIf(StrUtil.isBlank(title), ErrorCode.PARAMS_ERROR, "会话标题不能为空");
        ThrowUtils.throwIf(title.length() > MAX_SESSION_TITLE_LENGTH, ErrorCode.PARAMS_ERROR,
                "会话标题长度不能超过 " + MAX_SESSION_TITLE_LENGTH + " 字");

        UserAiChatSession session = getSessionByChatId(chatId, loginUser.getId());
        ThrowUtils.throwIf(session == null, ErrorCode.NOT_FOUND_ERROR, "会话不存在");

        UserAiChatSession updateSession = new UserAiChatSession();
        updateSession.setId(session.getId());
        updateSession.setTitle(title);
        return userAiChatSessionMapper.updateById(updateSession) > 0;
    }

    @Override
    public boolean pinSession(AiChatSessionPinRequest pinRequest, User loginUser) {
        ThrowUtils.throwIf(loginUser == null || loginUser.getId() == null, ErrorCode.NOT_LOGIN_ERROR);
        ThrowUtils.throwIf(pinRequest == null, ErrorCode.PARAMS_ERROR);

        String chatId = StrUtil.trim(pinRequest.getChatId());
        ThrowUtils.throwIf(StrUtil.isBlank(chatId), ErrorCode.PARAMS_ERROR, "会话 id 不能为空");

        Integer isPinned = pinRequest.getIsPinned();
        ThrowUtils.throwIf(isPinned == null || (isPinned != 0 && isPinned != 1),
                ErrorCode.PARAMS_ERROR, "置顶参数错误");

        UserAiChatSession session = getSessionByChatId(chatId, loginUser.getId());
        ThrowUtils.throwIf(session == null, ErrorCode.NOT_FOUND_ERROR, "会话不存在");

        UserAiChatSession updateSession = new UserAiChatSession();
        updateSession.setId(session.getId());
        updateSession.setIsPinned(isPinned);
        return userAiChatSessionMapper.updateById(updateSession) > 0;
    }

    @Override
    public boolean deleteSession(AiChatSessionDeleteRequest deleteRequest, User loginUser) {
        ThrowUtils.throwIf(loginUser == null || loginUser.getId() == null, ErrorCode.NOT_LOGIN_ERROR);
        ThrowUtils.throwIf(deleteRequest == null, ErrorCode.PARAMS_ERROR);

        String chatId = StrUtil.trim(deleteRequest.getChatId());
        ThrowUtils.throwIf(StrUtil.isBlank(chatId), ErrorCode.PARAMS_ERROR, "会话 id 不能为空");

        UserAiChatSession session = getSessionByChatId(chatId, loginUser.getId());
        ThrowUtils.throwIf(session == null, ErrorCode.NOT_FOUND_ERROR, "会话不存在");

        int sessionDeleteRows = userAiChatSessionMapper.deleteById(session.getId());
        ThrowUtils.throwIf(sessionDeleteRows <= 0, ErrorCode.OPERATION_ERROR, "删除会话失败");

        userAiChatMessageMapper.delete(new LambdaQueryWrapper<UserAiChatMessage>()
                .eq(UserAiChatMessage::getUserId, loginUser.getId())
                .eq(UserAiChatMessage::getConversationId, chatId));
        return true;
    }

    @Override
    public Page<AiChatMessageVO> listChatMessageByPage(AiChatMessageQueryRequest queryRequest, User loginUser) {
        ThrowUtils.throwIf(loginUser == null || loginUser.getId() == null, ErrorCode.NOT_LOGIN_ERROR);
        ThrowUtils.throwIf(queryRequest == null, ErrorCode.PARAMS_ERROR);

        String chatId = StrUtil.trim(queryRequest.getChatId());
        ThrowUtils.throwIf(StrUtil.isBlank(chatId), ErrorCode.PARAMS_ERROR, "会话 id 不能为空");

        UserAiChatSession session = getSessionByChatId(chatId, loginUser.getId());
        ThrowUtils.throwIf(session == null, ErrorCode.NOT_FOUND_ERROR, "会话不存在");

        long current = Math.max(1, queryRequest.getCurrent());
        long pageSize = Math.max(1, Math.min(MAX_PAGE_SIZE, queryRequest.getPageSize()));

        LambdaQueryWrapper<UserAiChatMessage> queryWrapper = new LambdaQueryWrapper<UserAiChatMessage>()
                .eq(UserAiChatMessage::getUserId, loginUser.getId())
                .eq(UserAiChatMessage::getConversationId, chatId)
                .orderByAsc(UserAiChatMessage::getCreateTime)
                .orderByAsc(UserAiChatMessage::getId);

        Page<UserAiChatMessage> messagePage = userAiChatMessageMapper.selectPage(new Page<>(current, pageSize), queryWrapper);
        Page<AiChatMessageVO> voPage = new Page<>(current, pageSize, messagePage.getTotal());

        List<UserAiChatMessage> messageList = messagePage.getRecords();
        if (CollUtil.isEmpty(messageList)) {
            voPage.setRecords(Collections.emptyList());
            return voPage;
        }

        List<AiChatMessageVO> voList = new ArrayList<>(messageList.size());
        for (UserAiChatMessage message : messageList) {
            AiChatMessageVO vo = new AiChatMessageVO();
            vo.setId(message.getId());
            vo.setChatId(message.getConversationId());
            vo.setChatType(session.getChatType());
            vo.setRoleType(message.getRoleType());
            vo.setContent(message.getContent());
            vo.setCreateTime(message.getCreateTime());
            voList.add(vo);
        }
        voPage.setRecords(voList);
        return voPage;
    }

    private List<UserAiChatMessage> getRecentMessages(String chatId, Long userId) {
        List<UserAiChatMessage> messageList = userAiChatMessageMapper.selectList(
                new LambdaQueryWrapper<UserAiChatMessage>()
                        .eq(UserAiChatMessage::getUserId, userId)
                        .eq(UserAiChatMessage::getConversationId, chatId)
                        .orderByDesc(UserAiChatMessage::getCreateTime)
                        .orderByDesc(UserAiChatMessage::getId)
                        .last("limit " + MAX_CONTEXT_SIZE)
        );
        if (CollUtil.isEmpty(messageList)) {
            return Collections.emptyList();
        }
        Collections.reverse(messageList);
        return messageList;
    }

    private void saveChatMessage(Long userId, String chatId, String roleType, String content) {
        UserAiChatMessage message = new UserAiChatMessage();
        message.setUserId(userId);
        message.setConversationId(chatId);
        message.setRoleType(roleType);
        message.setContent(content);
        int insertRows = userAiChatMessageMapper.insert(message);
        ThrowUtils.throwIf(insertRows <= 0, ErrorCode.OPERATION_ERROR, "保存聊天记录失败");
    }

    private void updateSessionAfterChat(UserAiChatSession session, String chatType, String userMessage) {
        if (session == null) {
            return;
        }
        UserAiChatSession updateSession = new UserAiChatSession();
        updateSession.setId(session.getId());
        updateSession.setChatType(chatType);
        updateSession.setUpdateTime(new Date());

        if (StrUtil.isBlank(session.getTitle()) || DEFAULT_SESSION_TITLE.equals(session.getTitle())) {
            updateSession.setTitle(buildSessionTitle(userMessage));
        }
        userAiChatSessionMapper.updateById(updateSession);
    }

    private String buildSessionTitle(String userMessage) {
        String title = StrUtil.trimToEmpty(userMessage);
        if (title.length() <= 18) {
            return title;
        }
        return title.substring(0, 18) + "...";
    }

    private String buildSystemPrompt(AiChatTypeEnum chatTypeEnum) {
        if (AiChatTypeEnum.DRAW.equals(chatTypeEnum)) {
            return SYSTEM_PROMPT_DRAW;
        }
        return SYSTEM_PROMPT_CS;
    }

    private String appendCsRagContext(String systemPrompt, String ragContext) {
        if (StrUtil.isBlank(ragContext)) {
            return systemPrompt;
        }
        return systemPrompt
                + "\n\n【项目知识库检索结果】\n"
                + ragContext
                + "\n\n请严格依据上方检索结果和当前项目已实现功能回答；"
                + "若检索结果未覆盖，请明确说明“当前知识库未提供该信息”或“当前项目未实现”。";
    }

    private String retrieveCsRagContext(String userMessage) {
        if (StrUtil.isBlank(userMessage) || !applicationContext.containsBean("csKnowledgeRagService")) {
            return "";
        }
        try {
            Object ragServiceBean = applicationContext.getBean("csKnowledgeRagService");
            Method method = ragServiceBean.getClass().getMethod("retrieveContext", String.class);
            Object result = method.invoke(ragServiceBean, userMessage);
            return result instanceof String ? (String) result : "";
        } catch (Exception e) {
            return "";
        }
    }

    private AiChatTypeEnum normalizeChatType(String chatType) {
        String value = StrUtil.blankToDefault(StrUtil.trim(chatType), AiChatTypeEnum.CS.getValue());
        AiChatTypeEnum chatTypeEnum = AiChatTypeEnum.getEnumByValue(value);
        ThrowUtils.throwIf(chatTypeEnum == null, ErrorCode.PARAMS_ERROR, "聊天类型不合法");
        return chatTypeEnum;
    }

    private UserAiChatSession getSessionByChatId(String chatId, Long userId) {
        return userAiChatSessionMapper.selectOne(new LambdaQueryWrapper<UserAiChatSession>()
                .eq(UserAiChatSession::getConversationId, chatId)
                .eq(UserAiChatSession::getUserId, userId)
                .last("limit 1"));
    }
}
