package com.xinba.service.chat.impl;

import com.xinba.common.chat.domain.dto.request.ChatRequest;
import com.xinba.common.chat.domain.vo.chat.ChatModelVo;
import com.xinba.domain.bo.chat.ChatSessionBo;
import com.xinba.domain.vo.chat.ChatSessionVo;
import com.xinba.enums.ChatModeType;
import com.xinba.service.chat.AbstractChatService;
import com.xinba.service.chat.IChatSessionService;
import com.xinba.service.chat.impl.provider.DifyStreamingChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

/**
 * Dify 模型供应商的聊天消息业务实现层
 *
 * @author wudz
 * @date 2026-07-11
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class DifyChatServiceImpl implements AbstractChatService {

    private final IChatSessionService chatSessionService;

    @Override
    public StreamingChatModel buildStreamingChatModel(ChatModelVo chatModelVo, ChatRequest chatRequest) {
        String sessionIdStr = chatRequest.getSessionId();
        Long sessionId = sessionIdStr != null ? Long.valueOf(sessionIdStr) : null;
        String currentConversationId = null;

        // 1. 获取会话记录以获取已绑定的 Dify 会话 ID
        if (sessionId != null) {
            ChatSessionVo sessionVo = chatSessionService.queryById(sessionId);
            if (sessionVo != null) {
                currentConversationId = sessionVo.getConversationId();
            }
        }

        final Long finalSessionId = sessionId;
        // 2. 实例化 Dify 流式大模型适配器，并传入 userId 维持多轮属主身份一致
        return new DifyStreamingChatModel(
                chatModelVo.getApiHost(),
                chatModelVo.getApiKey(),
                currentConversationId,
                chatRequest.getUserId(),
                (newConversationId) -> {
                    if (finalSessionId != null && StringUtils.isNotBlank(newConversationId)) {
                        // 如果本地的会话还没有绑定 Dify 的会话 ID，则自动异步绑定它
                        ChatSessionVo sessionVo = chatSessionService.queryById(finalSessionId);
                        if (sessionVo != null && StringUtils.isBlank(sessionVo.getConversationId())) {
                            ChatSessionBo bo = new ChatSessionBo();
                            bo.setId(finalSessionId);
                            bo.setConversationId(newConversationId);
                            chatSessionService.updateByBo(bo);
                            log.info("[Dify集成] 会话 {} 成功绑定 Dify 云端会话 ID: {}", finalSessionId, newConversationId);
                        }
                    }
                }
        );
    }

    @Override
    public String getProviderName() {
        // 返回在 ChatModeType 里新定义的 Dify 供应商标识
        return ChatModeType.DIFY.getCode();
    }
}
