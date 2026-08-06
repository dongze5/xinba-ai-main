package com.xinba.service.chat.impl.provider;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.StreamingChatResponseHandler;
import io.github.imfangs.dify.client.DifyChatflowClient;
import io.github.imfangs.dify.client.DifyClientFactory;
import io.github.imfangs.dify.client.callback.ChatflowStreamCallback;
import io.github.imfangs.dify.client.enums.ResponseMode;
import io.github.imfangs.dify.client.event.ErrorEvent;
import io.github.imfangs.dify.client.event.MessageEndEvent;
import io.github.imfangs.dify.client.event.MessageEvent;
import io.github.imfangs.dify.client.event.MessageFileEvent;
import io.github.imfangs.dify.client.event.WorkflowFinishedEvent;
import lombok.extern.slf4j.Slf4j;

import com.xinba.common.sse.utils.SseMessageUtils;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
    // 当前活跃的 Dify 连接引用（chat() 内创建），供外部取消流式任务（前端断开连接时停止生成）
    private volatile DifyChatflowClient activeChatClient;
    // 当前任务的 taskId（来自事件流），用于调用 Dify 官方 stop 接口让服务端主动停止生成
    private volatile String currentTaskId;
    // 已取消标记：停止后忽略后续事件、不保存不扣积分（Dify 停止后可能仍会发 message_end）
    private volatile boolean cancelled;

    public DifyStreamingChatModel(String apiHost, String apiKey, String conversationId, Long userId, Consumer<String> onConversationIdReceived) {
        this.apiHost = apiHost;
        this.apiKey = apiKey;
        this.conversationId = conversationId;
        this.userId = userId;
        this.onConversationIdReceived = onConversationIdReceived;
    }

    /**
     * 取消当前流式请求（真正的停止）：
     * 1) 先调用 Dify 官方 stop 接口（POST /chat-messages/{taskId}/stop，SDK 1.6.0 的 stopChatMessage），
     *    让 Dify 服务端主动停止生成——仅断开连接不可靠（Dify 会照常生成完）；
     * 2) 再关闭连接兜底；
     * 3) 置 cancelled 标记，后续事件（含 message_end）不再保存/扣积分。
     */
    public void cancel() {
        this.cancelled = true;
        DifyChatflowClient client = this.activeChatClient;
        if (client == null) {
            return;
        }
        String taskId = this.currentTaskId;
        if (taskId != null && !taskId.isEmpty()) {
            try {
                log.info("[Dify大模型-SDK] 调用 Dify stop 接口停止生成, taskId: {}", taskId);
                client.stopChatMessage(taskId, "user_" + (userId != null ? userId : "guest"));
            } catch (Exception e) {
                log.warn("[Dify大模型-SDK] 调用 Dify stop 接口失败: {}", e.getMessage());
            }
        }
        try {
            client.close();
        } catch (Exception ignore) {}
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
        // 使用工作流编排对话型应用客户端（Chatflow）：工作流应用的真实 token 消耗在 workflow_finished 事件返回
        DifyChatflowClient chatClient = DifyClientFactory.createChatWorkflowClient(baseUrl, apiKey, customClient);
        // 暴露当前活跃连接，供外部（前端断开连接时）调用 cancel() 中断流式任务
        this.activeChatClient = chatClient;
        // 每次请求重置停止状态与 taskId
        this.cancelled = false;
        this.currentTaskId = null;
        StringBuilder fullAnswerBuilder = new StringBuilder();
        // 工作流完成事件携带的 token 消耗（工作流应用的 message_end.metadata.usage 通常为空，用它兜底扣积分）
        java.util.concurrent.atomic.AtomicInteger workflowTotalTokens = new java.util.concurrent.atomic.AtomicInteger(0);
        // 记录本会话已推送的图片 URL，Dify 可能对同一文件重复下发 message_file 事件，
        // 若不去重会反复推送同一张图片地址，前端表现为「一直循环打印 2F%2F%」（URL 编码地址）
        Set<String> pushedImageUrls = new HashSet<>();

        try {
            chatClient.sendChatMessageStream(sdkMessage, new ChatflowStreamCallback() {
                private void closeClient() {
                    try {
                        chatClient.close();
                    } catch (Exception ignore) {}
                }

                @Override
                public void onMessage(MessageEvent event) {
                    // 已停止：不再转发任何内容
                    if (cancelled) return;
                    // 记录 taskId，供 cancel() 调用 Dify stop 接口
                    if (event.getTaskId() != null && !event.getTaskId().isEmpty()) {
                        currentTaskId = event.getTaskId();
                    }
                    String answer = event.getAnswer();
                    if (answer != null && !answer.isEmpty()) {
                        log.info("[Dify流式吐字计时] 收到 token 片段 (message): {}, 毫秒时间戳: {}", answer, System.currentTimeMillis());
                        fullAnswerBuilder.append(answer);
                        handler.onPartialResponse(answer);
                    }
                }

                @Override
                public void onAgentMessage(io.github.imfangs.dify.client.event.AgentMessageEvent event) {
                    // 已停止：不再转发任何内容
                    if (cancelled) return;
                    if (event.getTaskId() != null && !event.getTaskId().isEmpty()) {
                        currentTaskId = event.getTaskId();
                    }
                    String answer = event.getAnswer();
                    if (answer != null && !answer.isEmpty()) {
                        log.info("[Dify流式吐字计时] 收到 token 片段 (agent_message): {}, 毫秒时间戳: {}", answer, System.currentTimeMillis());
                        fullAnswerBuilder.append(answer);
                        handler.onPartialResponse(answer);
                    }
                }

                @Override
                public void onAgentThought(io.github.imfangs.dify.client.event.AgentThoughtEvent event) {
                    // 已停止：不再转发任何内容
                    if (cancelled) return;
                    if (event.getTaskId() != null && !event.getTaskId().isEmpty()) {
                        currentTaskId = event.getTaskId();
                    }
                    String thought = event.getThought();
                    if (thought != null && !thought.isEmpty()) {
                        log.info("[Dify流式思考计时] 收到 token 片段 (agent_thought): {}, 毫秒时间戳: {}", thought, System.currentTimeMillis());
                        // 专门发送推理/思考内容事件到前端，使其一字字流式在“思考中”折叠框中吐出，且不污染最终的回答正文
                        SseMessageUtils.sendReasoning(userId, thought);
                    }
                }

                @Override
                public void onMessageFile(MessageFileEvent event) {
                    // 已停止：不再转发任何内容
                    if (cancelled) return;
                    if (event.getTaskId() != null && !event.getTaskId().isEmpty()) {
                        currentTaskId = event.getTaskId();
                    }
                    // Dify 的图片/文件通过独立的 message_file 事件（MessageFileEvent）实时下发（实时性最好），
                    // 故在此透传图片；1.6.0 的 MessageEndEvent 虽有 files 汇总，但实时通道体验更佳。
                    String type = event.getType();
                    String url = event.getUrl();
                    // 仅渲染图片类型（type 示例：image / image/png），文档等不按图片处理
                    if (url == null || url.isEmpty() || type == null || !type.toLowerCase().contains("image")) {
                        return;
                    }
                    // 同一 URL 去重：Dify 可能重复下发同一文件事件（工作流节点/重试），
                    // 不跳过会导致前端反复收到同一图片地址，表现为「一直循环打印 2F%2F%」
                    if (!pushedImageUrls.add(url)) {
                        log.warn("[Dify大模型-SDK] 忽略重复图片事件: {}", url);
                        return;
                    }
                    log.info("[Dify大模型-SDK] 收到图片文件事件: type={}, url={}", type, url);
                    // 以 markdown 图片语法作为增量推送，复用既有文本流式通道，前端 marked + mp-html 实时渲染图片
                    handler.onPartialResponse("\n\n![图片](" + url + ")\n");
                }

                @Override
                public void onMessageEnd(MessageEndEvent event) {
                    // 已被用户停止：即使 Dify 仍发来 message_end，也不保存、不扣积分
                    if (cancelled) {
                        log.info("[Dify大模型-SDK] 流已被停止，跳过保存与扣积分");
                        closeClient();
                        return;
                    }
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
                    // 工作流（Chatflow）应用的 message_end.metadata.usage 通常为空，
                    // 用 workflow_finished.data.total_tokens 兜底，保证积分正常扣除
                    if (langchainUsage == null && workflowTotalTokens.get() > 0) {
                        int total = workflowTotalTokens.get();
                        langchainUsage = new dev.langchain4j.model.output.TokenUsage(0, total, total);
                        log.info("[Dify大模型-SDK] 使用 workflow_finished Token 消耗兜底. total: {}", total);
                    }

                    try {
                        // 2. 宣告流式生成正常结束，并将包含 TokenUsage 的 ChatResponse 投递给业务层保存数据库
                        handler.onCompleteResponse(dev.langchain4j.model.chat.response.ChatResponse.builder()
                                .aiMessage(dev.langchain4j.data.message.AiMessage.from(fullAnswer))
                                .tokenUsage(langchainUsage)
                                .build());
                    } finally {
                        // 无论业务层保存是否异常，都必须关闭 Dify 连接，
                        // 否则 OkHttp 连接残留会让 Dify 服务端误以为流仍在继续，持续下发事件（前端表现为循环打印）
                        closeClient();
                    }
                }

                @Override
                public void onWorkflowFinished(WorkflowFinishedEvent event) {
                    // 工作流（Chatflow）应用的 token 消耗在 workflow_finished.data.total_tokens 返回，
                    // message_end 的 metadata.usage 对工作流应用为空，此处记录供 onMessageEnd 兜底扣积分
                    if (event != null && event.getData() != null && event.getData().getTotalTokens() != null) {
                        workflowTotalTokens.set(event.getData().getTotalTokens());
                        log.info("[Dify大模型-SDK] 工作流完成，totalTokens: {}", workflowTotalTokens.get());
                    }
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
        } finally {
            // 兜底关闭 Dify 连接：任何异常路径都必须释放连接，
            // 否则 OkHttp 连接残留会让 Dify 服务端持续下发事件（前端表现为「一直循环打印 2F%2F%」）
            try {
                chatClient.close();
            } catch (Exception ignore) {}
        }
    }
}
