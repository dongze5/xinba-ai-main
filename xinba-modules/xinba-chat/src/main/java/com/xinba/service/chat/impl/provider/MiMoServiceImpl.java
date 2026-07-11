package com.xinba.service.chat.impl.provider;


import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.openai.OpenAiStreamingChatModel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.xinba.common.chat.domain.dto.request.ChatRequest;
import com.xinba.common.chat.domain.vo.chat.ChatModelVo;
import com.xinba.enums.ChatModeType;
import com.xinba.observability.MyChatModelListener;
import com.xinba.service.chat.AbstractChatService;
import org.springframework.stereotype.Service;

import java.util.List;


/**
 * 小米MiMo服务调用
 * <p>
 * 小米提供OpenAI兼容的API接口，支持MiMo等模型。
 *
 * @author ageerle
 * @date 2026/4/19
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class MiMoServiceImpl implements AbstractChatService {

    @Override
    public StreamingChatModel buildStreamingChatModel(ChatModelVo chatModelVo, ChatRequest chatRequest) {
        return OpenAiStreamingChatModel.builder()
            .baseUrl(chatModelVo.getApiHost())
            .apiKey(chatModelVo.getApiKey())
            .modelName(chatModelVo.getModelName())
            .listeners(List.of(new MyChatModelListener()))
            .returnThinking(chatRequest.getEnableThinking())
            .build();
    }

    @Override
    public String getProviderName() {
        return ChatModeType.XIAOMI.getCode();
    }

}
