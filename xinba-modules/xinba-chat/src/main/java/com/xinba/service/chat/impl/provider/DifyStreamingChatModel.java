package com.xinba.service.chat.impl.provider;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.StreamingChatResponseHandler;
import io.github.imfangs.dify.client.DifyChatClient;
import io.github.imfangs.dify.client.DifyClientFactory;
import io.github.imfangs.dify.client.callback.ChatStreamCallback;
import io.github.imfangs.dify.client.enums.ResponseMode;
import io.github.imfangs.dify.client.event.ErrorEvent;
import io.github.imfangs.dify.client.event.MessageEndEvent;
import io.github.imfangs.dify.client.event.MessageEvent;
import lombok.extern.slf4j.Slf4j;

import com.xinba.common.sse.utils.SseMessageUtils;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.function.Consumer;

/**
 * Dify 平台专属的 LangChain4j 流式大模型适配器（基于官方推荐的 dify-java-client SDK 实现）
 *
 * @author wudz
 * @date 2026-07-11
 */
@Slf4j
public class DifyStreamingChatModel implements StreamingChatModel {

    private final String apiHost;
    private final String apiKey;
    private final String conversationId;
    private final Long userId;
    private final Consumer<String> onConversationIdReceived;

    public DifyStreamingChatModel(String apiHost, String apiKey, String conversationId, Long userId, Consumer<String> onConversationIdReceived) {
        this.apiHost = apiHost;
        this.apiKey = apiKey;
        this.conversationId = conversationId;
        this.userId = userId;
        this.onConversationIdReceived = onConversationIdReceived;
    }

    @Override
    public void chat(ChatRequest request, StreamingChatResponseHandler handler) {
        log.info("[Dify大模型] 接收到基于 ChatRequest 的流式调用，转为 List<ChatMessage> 委托处理");
        if (request != null) {
            chat(request.messages(), handler);
        } else {
            handler.onError(new IllegalArgumentException("ChatRequest 不能为空"));
        }
    }

    @Override
    public void chat(List<ChatMessage> messages, StreamingChatResponseHandler handler) {
        // 1. 提取上下文消息列表中的最后一条用户提问消息
        String query = "你好"; // 默认提问
        if (messages != null && !messages.isEmpty()) {
            ChatMessage lastMessage = messages.get(messages.size() - 1);
            if (lastMessage instanceof UserMessage) {
                query = ((UserMessage) lastMessage).singleText();
            }
        }

        // 2. 规范化 Dify API 基准地址
        String baseUrl = apiHost;
        if (baseUrl == null || baseUrl.trim().isEmpty()) {
            handler.onError(new IllegalArgumentException("Dify API 厂商请求地址未配置"));
            return;
        }
        baseUrl = baseUrl.trim();
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }

        log.info("[Dify大模型-SDK] 开始基于 Dify Java SDK 发起流式请求。BaseURL: {}, 已绑定云端会话ID: {}", baseUrl, conversationId);

        // 3. 构建 SDK 的请求模型
        io.github.imfangs.dify.client.model.chat.ChatMessage sdkMessage = new io.github.imfangs.dify.client.model.chat.ChatMessage();
        sdkMessage.setQuery(query);
        // 传递固定的当前登录用户的真实 userId 标识，确保多轮会话（conversation_id）的 Owner 用户身份前后完全一致，防止 Dify 因校验挂起
        sdkMessage.setUser("user_" + (userId != null ? userId : "guest"));
        sdkMessage.setResponseMode(ResponseMode.STREAMING);

        Map<String, Object> inputs = new HashMap<>();
        inputs.put("type", "1"); // 始终注入必填的 inputs 参数防止 Dify 后端节点报错
        sdkMessage.setInputs(inputs);

        if (conversationId != null && !conversationId.trim().isEmpty()) {
            sdkMessage.setConversationId(conversationId.trim());
        }

        // 4. 调用 SDK 的流式接口进行传输，配置 60 秒超时以应对 Dify 云端在多轮对话中会话历史加载较慢的情形
        // 强制配置 NO_PROXY 直连，屏蔽本地 127.0.0.1:7890 系统代理残留的干扰
        okhttp3.OkHttpClient customClient = new okhttp3.OkHttpClient.Builder()
                .proxy(java.net.Proxy.NO_PROXY)
                .connectTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
                .readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
                .writeTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
                .build();
        DifyChatClient chatClient = DifyClientFactory.createChatClient(baseUrl, apiKey, customClient);
        StringBuilder fullAnswerBuilder = new StringBuilder();

        try {
            chatClient.sendChatMessageStream(sdkMessage, new ChatStreamCallback() {
                private void closeClient() {
                    try {
                        chatClient.close();
                    } catch (Exception ignore) {}
                }

                @Override
                public void onMessage(MessageEvent event) {
                    String answer = event.getAnswer();
                    if (answer != null && !answer.isEmpty()) {
                        log.info("[Dify流式吐字计时] 收到 token 片段 (message): {}, 毫秒时间戳: {}", answer, System.currentTimeMillis());
                        fullAnswerBuilder.append(answer);
                        handler.onPartialResponse(answer);
                    }
                }

                @Override
                public void onAgentMessage(io.github.imfangs.dify.client.event.AgentMessageEvent event) {
                    String answer = event.getAnswer();
                    if (answer != null && !answer.isEmpty()) {
                        log.info("[Dify流式吐字计时] 收到 token 片段 (agent_message): {}, 毫秒时间戳: {}", answer, System.currentTimeMillis());
                        fullAnswerBuilder.append(answer);
                        handler.onPartialResponse(answer);
                    }
                }

                @Override
                public void onAgentThought(io.github.imfangs.dify.client.event.AgentThoughtEvent event) {
                    String thought = event.getThought();
                    if (thought != null && !thought.isEmpty()) {
                        log.info("[Dify流式思考计时] 收到 token 片段 (agent_thought): {}, 毫秒时间戳: {}", thought, System.currentTimeMillis());
                        // 专门发送推理/思考内容事件到前端，使其一字字流式在“思考中”折叠框中吐出，且不污染最终的回答正文
                        SseMessageUtils.sendReasoning(userId, thought);
                    }
                }

                @Override
                public void onMessageEnd(MessageEndEvent event) {
                    String newConversationId = event.getConversationId();
                    String fullAnswer = fullAnswerBuilder.toString();
                    log.info("[Dify大模型-SDK] 收到流结束包 onMessageEnd。会话关联 ID: {}。完整回复内容: {}", newConversationId, fullAnswer);
                    if (newConversationId != null && !newConversationId.isEmpty() && onConversationIdReceived != null) {
                        onConversationIdReceived.accept(newConversationId);
                    }

                    // 1. 从事件元数据中提取 Dify 云端返回的真实 Token 消耗
                    dev.langchain4j.model.output.TokenUsage langchainUsage = null;
                    io.github.imfangs.dify.client.model.common.Metadata metadata = event.getMetadata();
                    io.github.imfangs.dify.client.model.common.Usage usage = (metadata != null) ? metadata.getUsage() : null;
                    if (usage != null) {
                        int inputTokens = usage.getPromptTokens() != null ? usage.getPromptTokens() : 0;
                        int outputTokens = usage.getCompletionTokens() != null ? usage.getCompletionTokens() : 0;
                        int totalTokens = usage.getTotalTokens() != null ? usage.getTotalTokens() : 0;
                        if (totalTokens == 0) {
                            totalTokens = inputTokens + outputTokens;
                        }
                        langchainUsage = new dev.langchain4j.model.output.TokenUsage(inputTokens, outputTokens, totalTokens);
                        log.info("[Dify大模型-SDK] 成功解析 Token 消耗. input: {}, output: {}, total: {}", inputTokens, outputTokens, totalTokens);
                    }
                    
                    // 2. 宣告流式生成正常结束，并将包含 TokenUsage 的 ChatResponse 投递给业务层保存数据库
                    handler.onCompleteResponse(dev.langchain4j.model.chat.response.ChatResponse.builder()
                            .aiMessage(dev.langchain4j.data.message.AiMessage.from(fullAnswer))
                            .tokenUsage(langchainUsage)
                            .build());
                            
                    closeClient();
                }

                @Override
                public void onError(ErrorEvent event) {
                    log.error("[Dify大模型-SDK] 收到 Dify 平台返回的流错误事件: {}", event.getMessage());
                    handler.onError(new RuntimeException("Dify SDK 运行报错: " + event.getMessage()));
                    closeClient();
                }

                @Override
                public void onException(Throwable e) {
                    log.error("[Dify大模型-SDK] 流式传输发生异常", e);
                    handler.onError(e);
                    closeClient();
                }
            });
        } catch (Exception e) {
            log.error("[Dify大模型-SDK] 启动流式请求时发生异常", e);
            handler.onError(e);
            try {
                chatClient.close();
            } catch (Exception ignore) {}
        }
    }
}
