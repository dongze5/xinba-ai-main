package com.xinba.service.chat.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.xinba.service.chat.IChatMessageService;
import com.xinba.service.knowledge.IKnowledgeInfoService;
import com.xinba.service.retrieval.KnowledgeRetrievalService;
import dev.langchain4j.agentic.AgenticServices;
import dev.langchain4j.agentic.supervisor.SupervisorAgent;
import dev.langchain4j.agentic.supervisor.SupervisorResponseStrategy;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.mcp.McpToolProvider;
import dev.langchain4j.mcp.client.DefaultMcpClient;
import dev.langchain4j.mcp.client.McpClient;
import dev.langchain4j.mcp.client.transport.McpTransport;
import dev.langchain4j.mcp.client.transport.stdio.StdioMcpTransport;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.StreamingChatModel;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.chat.response.StreamingChatResponseHandler;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.service.tool.ToolProvider;
import dev.langchain4j.skills.shell.ShellSkills;
import dev.langchain4j.rag.AugmentationRequest;
import dev.langchain4j.rag.AugmentationResult;
import dev.langchain4j.rag.DefaultRetrievalAugmentor;
import dev.langchain4j.rag.RetrievalAugmentor;
import dev.langchain4j.rag.query.Metadata;
import lombok.RequiredArgsConstructor;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import com.xinba.agent.ChartGenerationAgent;
import com.xinba.agent.EchartsAgent;
import com.xinba.agent.SkillsAgent;
import com.xinba.agent.SqlAgent;
import com.xinba.agent.WebSearchAgent;
import com.xinba.agent.tool.ExecuteSqlQueryTool;
import com.xinba.agent.tool.QueryAllTablesTool;
import com.xinba.agent.tool.QueryTableSchemaTool;
import com.xinba.common.chat.base.ThreadContext;
import com.xinba.common.chat.domain.dto.request.ChatRequest;
import com.xinba.common.chat.domain.dto.request.ReSumeRunner;
import com.xinba.common.chat.domain.dto.request.WorkFlowRunner;
import com.xinba.common.chat.domain.vo.chat.ChatModelVo;
import com.xinba.common.chat.enums.RoleType;
import com.xinba.common.chat.service.chat.IChatModelService;
import com.xinba.common.chat.service.chat.IChatService;
import com.xinba.common.chat.service.workFlow.IWorkFlowStarterService;
import com.xinba.common.core.utils.ObjectUtils;
import com.xinba.common.core.utils.StringUtils;
import com.xinba.common.satoken.utils.LoginHelper;
import com.xinba.common.sse.core.SseEmitterManager;
import com.xinba.common.sse.utils.SseMessageUtils;
import com.xinba.domain.bo.vector.QueryVectorBo;
import com.xinba.domain.vo.knowledge.KnowledgeInfoVo;
import com.xinba.factory.ChatServiceFactory;
import com.xinba.mcp.service.core.ToolProviderFactory;
import com.xinba.observability.*;
import com.xinba.service.chat.AbstractChatService;
import com.xinba.service.chat.IChatSessionService;
import com.xinba.service.chat.impl.memory.PersistentChatMemoryStore;
import com.xinba.service.chat.impl.provider.DifyStreamingChatModel;
import com.xinba.service.knowledge.retriever.CustomVectorRetriever;
import com.xinba.domain.bo.chat.ChatSessionBo;
import com.xinba.domain.vo.chat.ChatSessionVo;
import com.xinba.system.service.ISysPointsService;
import com.xinba.service.vector.VectorStoreService;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 聊天服务门面层
 * <p>
 * 作为统一入口，负责：
 * 1. 构建对话上下文
 * 2. 路由到对应的处理器
 *
 * @author ageerle@163.com
 * @date 2025/12/13
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class ChatServiceFacade implements IChatService {

    private static final Integer DEFAULT_MAX_MESSAGES = 20;

    private final IChatModelService chatModelService;

    private final ChatServiceFactory chatServiceFactory;

    private final IKnowledgeInfoService knowledgeInfoService;

    private final VectorStoreService vectorStoreService;

    private final KnowledgeRetrievalService knowledgeRetrievalService;

    private final SseEmitterManager sseEmitterManager;

    private final IChatMessageService chatMessageService;

    private final IChatSessionService chatSessionService;

    private final IWorkFlowStarterService workFlowStarterService;

    private final ToolProviderFactory toolProviderFactory;

    private final ISysPointsService pointsService;

    /**
     * 内存实例缓存，避免同一会话重复创建
     * Key: sessionId, Value: MessageWindowChatMemory实例
     */
    private static final Map<Object, MessageWindowChatMemory> memoryCache = new ConcurrentHashMap<>();

    /**
     * 当前活跃的 Dify 流式任务（userId → 模型实例），供 /chat/stop 主动取消实现「真停止」
     */
    private static final Map<Long, DifyStreamingChatModel> activeDifyModels = new ConcurrentHashMap<>();

    /**
     * 停止信号：用户已调用 /chat/stop 但对应流式任务尚未注册（前端"发送后立即返回"时 stop 请求可能先于 sseChat 注册到达），
     * 记录 userId → 时间戳，等 sseChat 注册时消费；仅 3 秒内的信号有效（过期的陈旧信号忽略，
     * 避免"超时失败/流已结束"场景下 stop 残留信号误伤用户下一次正常消息）
     */
    private static final Map<Long, Long> STOP_REQUESTED = new ConcurrentHashMap<>();



    /**
     * 统一聊天入口 - SSE流式响应
     *
     * @param chatRequest 聊天请求
     * @return SseEmitter
     */
    public SseEmitter sseChat(ChatRequest chatRequest) {

        // 4. 具体的服务实现
        Long userId = LoginHelper.getUserId();
        String tokenValue = StpUtil.getTokenValue();
        SseEmitter emitter = sseEmitterManager.connect(userId, tokenValue);

        // 余额前置校验：积分余额为 0 时禁止发起聊天（扣费在回复完成后才执行，若不禁聊 0 积分用户可无限白嫖）。
        // 每轮对话至少扣 1 积分，故余额 > 0 即允许
        if (pointsService.getBalance(userId) <= 0) {
            log.warn("用户 {} 积分余额为 0，禁止发起聊天", userId);
            SseMessageUtils.sendError(userId, "积分余额不足，请先充值后再聊天");
            SseMessageUtils.sendDone(userId);
            SseMessageUtils.completeConnection(userId, tokenValue);
            return emitter;
        }

        // 1. 根据模型名称查询完整配置
        ChatModelVo chatModelVo = chatModelService.selectModelByName(chatRequest.getModel());
        if (chatModelVo == null) {
            throw new IllegalArgumentException("模型不存在: " + chatRequest.getModel());
        }

        // 2. 构建上下文消息列表
        List<ChatMessage> contextMessages = buildContextMessages(chatRequest);

        chatRequest.setEmitter(emitter);
        chatRequest.setUserId(userId);
        chatRequest.setTokenValue(tokenValue);
        chatRequest.setChatModelVo(chatModelVo);
        chatRequest.setContextMessages(contextMessages);

        // 自动校验并回填/创建有效 SessionId
        Long sessionIdLong = getOrCreateSessionId(userId, chatRequest);

        // 向前端客户端回传最新的 SessionId，以便临时会话同步
        com.xinba.common.sse.utils.SseMessageUtils.sendSessionId(userId, String.valueOf(sessionIdLong));

        // 保存用户消息
        chatMessageService.saveChatMessage(userId, sessionIdLong, chatRequest.getContent(), RoleType.USER.getName(), chatRequest.getModel(), 0L);

        // 同步更新 chat_session 表的 session_content 字段为用户最新输入内容
        try {
            ChatSessionBo updateSessionBo = new ChatSessionBo();
            updateSessionBo.setId(sessionIdLong);
            updateSessionBo.setSessionContent(chatRequest.getContent());
            chatSessionService.updateByBo(updateSessionBo);
        } catch (Exception e) {
            log.warn("更新会话 session_content 失败, sessionId={}", sessionIdLong, e);
        }

        // 3. 处理特殊聊天模式（工作流、人机交互恢复、思考模式）
        SseEmitter sseEmitter = handleSpecialChatModes(chatRequest);
        if (sseEmitter != null) {
            return sseEmitter;
        }

        // 4. 路由服务提供商
        String providerCode = chatModelVo.getProviderCode();
        log.info("路由到服务提供商: {}, 模型: {}", providerCode, chatRequest.getModel());
        AbstractChatService chatService = chatServiceFactory.getOriginalService(providerCode);

        StreamingChatResponseHandler handler = createResponseHandler(userId, tokenValue,chatRequest);


        // 5. 发起对话
        StreamingChatModel streamingChatModel = chatService.buildStreamingChatModel(chatModelVo, chatRequest);
        // [停止排查] 打印模型实际类型，确认 instanceof DifyStreamingChatModel 分支是否命中
        log.info("[停止排查] 流式模型实际类型: {}, userId: {}", streamingChatModel.getClass().getName(), userId);

        // 前端断开连接时取消 Dify 流式任务：前端 abort 只断开了 HTTP 连接，后端 Dify 流仍会跑完并保存完整回复（"假停止"）。
        // SSE 断开感知不可靠（流太快时后端在感知前已 send 完），故同时注册到活跃表，由 /chat/stop 主动中断（可靠）。
        if (streamingChatModel instanceof DifyStreamingChatModel difyStreamingChatModel) {
            emitter.onCompletion(() -> difyStreamingChatModel.cancel());
            emitter.onTimeout(() -> difyStreamingChatModel.cancel());
            emitter.onError(e -> difyStreamingChatModel.cancel());
            // 消费停止信号：用户在本请求注册前已调用 /chat/stop（发送后立即返回）→ 直接跳过本次生成，
            // 不发起 Dify 请求、不保存 AI 回复、不扣积分；仅 3 秒内的信号有效（过期的陈旧信号忽略，
            // 避免"超时失败/流已结束"场景的 stop 残留误伤用户下一次正常消息）
            Long stopRequestedAt = STOP_REQUESTED.remove(userId);
            if (stopRequestedAt != null && System.currentTimeMillis() - stopRequestedAt <= 3000) {
                log.info("用户 {} 在流注册前已请求停止，跳过本次生成", userId);
                emitter.complete();
                return emitter;
            }
            // 注册当前活跃的 Dify 流，供 stopCurrentChat() 主动取消（幂等，与 emitter 回调并存）
            log.info("[停止排查] 注册活跃 Dify 流, userId: {}", userId);
            activeDifyModels.put(userId, difyStreamingChatModel);
            try {
                streamingChatModel.chat(contextMessages, handler);
            } finally {
                log.info("[停止排查] 移除活跃 Dify 流, userId: {}", userId);
                activeDifyModels.remove(userId);
            }
        } else {
            log.info("[停止排查] 模型不是 DifyStreamingChatModel，走普通 chat");
            streamingChatModel.chat(contextMessages, handler);
        }
        return emitter;
    }

    /**
     * 主动停止当前用户的流式生成（由 /chat/stop 接口调用）。
     * 前端 abort 只断开了 HTTP 连接，后端 Dify 流仍会跑完并保存/扣积分；
     * 此方法立即关闭活跃的 Dify 连接，使流中断、不再保存与扣积分（真正的停止）。
     */
    public void stopCurrentChat() {
        Long userId = LoginHelper.getUserId();
        log.info("[停止排查] stop 请求 userId: {}", userId);
        DifyStreamingChatModel model = activeDifyModels.remove(userId);
        if (model != null) {
            log.info("用户 {} 主动停止聊天，已取消 Dify 流式任务", userId);
            model.cancel();
        } else {
            // 流式任务可能尚未注册（前端"发送后立即返回"时 /chat/stop 抢先到达），
            // 记录停止信号（带时间戳），sseChat 注册时消费它并直接跳过本次生成；
            // 若 3 秒内未被消费（说明流已结束/超时失败等），自动过期不影响后续消息
            STOP_REQUESTED.put(userId, System.currentTimeMillis());
            log.warn("用户 {} 主动停止聊天，流式任务尚未注册，已记录停止信号等待消费", userId);
        }
    }

    /**
     * 处理特殊聊天模式（工作流、人机交互恢复、思考模式）
     *
     * @param chatRequest      聊天请求
     * @return 如果需要提前返回则返回SseEmitter，否则返回null
     */
    private SseEmitter handleSpecialChatModes(ChatRequest chatRequest) {
        // 处理工作流对话
        if (chatRequest.getEnableWorkFlow()) {
            log.info("处理工作流对话,会话: {}", chatRequest.getSessionId());

            WorkFlowRunner runner = chatRequest.getWorkFlowRunner();
            if (ObjectUtils.isEmpty(runner)) {
                log.warn("工作流参数为空");
            }
            return workFlowStarterService.streaming(
                ThreadContext.getCurrentUser(),
                runner.getUuid(),
                runner.getInputs(),
                chatRequest.getSessionId() != null ? Long.valueOf(chatRequest.getSessionId()) : null
            );
        }

        // 处理人机交互恢复
        if (chatRequest.getIsResume()) {
            log.info("处理人机交互恢复");
            ReSumeRunner reSumeRunner = chatRequest.getReSumeRunner();
            if (ObjectUtils.isEmpty(reSumeRunner)) {
                log.warn("人机交互恢复参数为空");
            }
            workFlowStarterService.resumeFlow(
                reSumeRunner.getRuntimeUuid(),
                reSumeRunner.getFeedbackContent(),
                chatRequest.getEmitter()
            );

            return chatRequest.getEmitter();

        }
        // 处理思考模式
        if (chatRequest.getEnableThinking()) {
           return handleThinkingMode(chatRequest);
        }

        return null;
    }

    /**
     * 处理思考模式
     *
     * @param chatRequest     聊天请求
     */
    private SseEmitter handleThinkingMode(ChatRequest chatRequest) {
        // 配置监督者模型
        OpenAiChatModel plannerModel = OpenAiChatModel.builder()
            .baseUrl(chatRequest.getChatModelVo().getApiHost())
            .apiKey(chatRequest.getChatModelVo().getApiKey())
            .modelName(chatRequest.getChatModelVo().getModelName())
            .build();

        // 动态适配当前操作系统（Windows vs Mac/Linux）
        String osName = System.getProperty("os.name").toLowerCase();
        String npxCmd = osName.contains("win") ? "C:\\Program Files\\nodejs\\npx.cmd" : "npx";
        Long userId = chatRequest.getUserId();
        String userDir = System.getProperty("user.dir");

        List<McpClient> activeMcpClients = new ArrayList<>();

        // 尝试构建 Playwright MCP 客户端（自动捕获异常）
        try {
            McpTransport playwrightTransport = new StdioMcpTransport.Builder()
                .command(List.of(npxCmd, "-y", "@playwright/mcp@latest"))
                .logEvents(true)
                .build();

            McpClient playwrightMcpClient = new DefaultMcpClient.Builder()
                .transport(playwrightTransport)
                .listener(new MyMcpClientListener(userId))
                .build();
            activeMcpClients.add(playwrightMcpClient);
        } catch (Exception e) {
            log.warn("构建 Playwright MCP 客户端失败，自动降级跳过: {}", e.getMessage());
        }

        // 尝试构建 Filesystem MCP 客户端（自动捕获异常）
        try {
            McpTransport filesystemTransport = new StdioMcpTransport.Builder()
                .command(List.of(npxCmd, "-y", "@modelcontextprotocol/server-filesystem", userDir))
                .logEvents(true)
                .build();

            McpClient filesystemMcpClient = new DefaultMcpClient.Builder()
                .transport(filesystemTransport)
                .listener(new MyMcpClientListener(userId))
                .build();
            activeMcpClients.add(filesystemMcpClient);
        } catch (Exception e) {
            log.warn("构建 Filesystem MCP 客户端失败，自动降级跳过: {}", e.getMessage());
        }

        // 组合可用 MCP 工具提供者
        ToolProvider toolProvider = null;
        if (!activeMcpClients.isEmpty()) {
            toolProvider = McpToolProvider.builder()
                .mcpClients(activeMcpClients)
                .build();
        }

        // ========== LangChain4j Skills 基本用法 ==========
        // 通过 SKILL.md 文件定义，LLM 按需通过 activate_skill 工具加载
        // 加载 Skills - 使用相对路径，基于项目根目录
        java.nio.file.Path skillsPath = java.nio.file.Path.of(userDir, "xinba-admin/src/main/resources/skills");

        // 自动过滤并清理 macOS 系统自动生成的 .DS_Store 干扰文件
        try (java.util.stream.Stream<java.nio.file.Path> paths = java.nio.file.Files.walk(skillsPath)) {
            paths.filter(p -> p.getFileName().toString().equals(".DS_Store"))
                 .forEach(p -> { try { java.nio.file.Files.deleteIfExists(p); } catch (Exception ignored) {} });
        } catch (Exception ignored) {}

        List<dev.langchain4j.skills.FileSystemSkill> skillsList = java.util.Collections.emptyList();
        try {
            skillsList = dev.langchain4j.skills.FileSystemSkillLoader.loadSkills(skillsPath);
        } catch (Exception e) {
            log.warn("加载 Skills 目录失败，已自动降级跳过: {}", e.getMessage());
        }

        // 收集所有可用的子 Agent 实例
        List<Object> subAgentList = new ArrayList<>();

        // 构建子 Agent 1: WebSearchAgent
        var searchAgentBuilder = AgenticServices.agentBuilder(WebSearchAgent.class)
            .chatModel(plannerModel)
            .listener(new MyAgentListener());
        if (toolProvider != null) {
            searchAgentBuilder.toolProvider(toolProvider);
        }
        WebSearchAgent searchAgent = searchAgentBuilder.build();
        subAgentList.add(searchAgent);

        // 仅当 skillsList 非空时才初始化 ShellSkills 和 SkillsAgent；若为空则自动忽略，避免触发框架的 ensureNotEmpty 强校验
        if (skillsList != null && !skillsList.isEmpty()) {
            try {
                ShellSkills skills = ShellSkills.from(skillsList);
                SkillsAgent skillsAgent = AgenticServices.agentBuilder(SkillsAgent.class)
                    .chatModel(plannerModel)
                    .systemMessage("You have access to the following skills:\n" + skills.formatAvailableSkills()
                        + "\nWhen the user's request relates to one of these skills, activate it first using the `activate_skill` tool before proceeding.")
                    .toolProvider(skills.toolProvider())
                    .build();
                subAgentList.add(skillsAgent);
            } catch (Exception e) {
                log.warn("初始化 SkillsAgent 失败，已自动忽略: {}", e.getMessage());
            }
        }

        // 构建子 Agent 3: SqlAgent - 负责数据库查询
        SqlAgent sqlAgent = AgenticServices.agentBuilder(SqlAgent.class)
            .chatModel(plannerModel)
            .tools(new QueryAllTablesTool(), new QueryTableSchemaTool(), new ExecuteSqlQueryTool())
            .listener(new MyAgentListener())
            .build();
        subAgentList.add(sqlAgent);

        // 构建子 Agent 4: ChartGenerationAgent - 负责图表生成
        ChartGenerationAgent chartGenerationAgent = AgenticServices.agentBuilder(ChartGenerationAgent.class)
            .chatModel(plannerModel)
            .listener(new MyAgentListener())
            .build();
        subAgentList.add(chartGenerationAgent);

        // 构建子 Agent 5: EchartsAgent - 负责数据可视化（结合 SQL 查询生成 Echarts 图表）
        EchartsAgent echartsAgent = AgenticServices.agentBuilder(EchartsAgent.class)
            .chatModel(plannerModel)
            .tools(new QueryAllTablesTool(), new QueryTableSchemaTool(), new ExecuteSqlQueryTool())
            .listener(new MyAgentListener())
            .build();
        subAgentList.add(echartsAgent);

        // 构建监督者 Agent - 动态传入可用的子 Agent 数组
        SupervisorAgent supervisor = AgenticServices.supervisorBuilder()
            .chatModel(plannerModel)
            .subAgents(subAgentList.toArray())
            .responseStrategy(SupervisorResponseStrategy.LAST)
            .build();

        String tokenValue = chatRequest.getTokenValue();

        // 异步执行 supervisor，避免阻塞 HTTP 请求线程导致 SSE 事件被缓冲
        CompletableFuture.runAsync(() -> {
            try {
                String result = supervisor.invoke(chatRequest.getContent());
                SseMessageUtils.sendContent(userId, result);
                SseMessageUtils.sendDone(userId);
            } catch (Exception e) {
                log.error("Supervisor 执行失败", e);
                SseMessageUtils.sendError(userId, e.getMessage());
            } finally {
                SseMessageUtils.completeConnection(userId, tokenValue);
            }
        });
        return chatRequest.getEmitter();
    }

    /**
     * 支持外部 handler 的对话接口（跨模块调用）
     * 同时发送到 SSE 和外部 handler
     *
     * @param chatRequest     聊天请求
     * @param externalHandler 外部响应处理器（可为 null）
     */
    @Override
    public void chat(ChatRequest chatRequest, StreamingChatResponseHandler externalHandler) {
        // 1. 根据模型名称查询完整配置
        ChatModelVo chatModelVo = chatModelService.selectModelByName(chatRequest.getModel());
        if (chatModelVo == null) {
            throw new IllegalArgumentException("模型不存在: " + chatRequest.getModel());
        }

        // 3. 路由服务提供商
        String providerCode = chatModelVo.getProviderCode();
        log.info("跨模块调用 - 路由到服务提供商: {}, 模型: {}", providerCode, chatRequest.getModel());
        AbstractChatService chatService = chatServiceFactory.getOriginalService(providerCode);

        // 4. 获取用户信息
        Long userId = LoginHelper.getUserId();
        String tokenValue = StpUtil.getTokenValue();

        // 5. 建立 SSE 连接（用于前端监听）
        sseEmitterManager.connect(userId, tokenValue);

        // 保存用户消息
        Long sessionIdLong = chatRequest.getSessionId() != null ? Long.valueOf(chatRequest.getSessionId()) : null;
        chatMessageService.saveChatMessage(userId, sessionIdLong, chatRequest.getContent(), RoleType.USER.getName(), chatRequest.getModel(), 0L);

        // 6. 创建组合 handler：同时发送到 SSE 和外部 handler
        StreamingChatResponseHandler combinedHandler = createCombinedHandler(userId, tokenValue, externalHandler);

        // 7. 发起对话
        StreamingChatModel streamingChatModel = chatService.buildStreamingChatModel(chatModelVo, chatRequest);
        streamingChatModel.chat(chatRequest.getContent(), combinedHandler);
    }

    /**
     * 实现接口默认方法 - 不带 handler 的调用
     */
    @Override
    public SseEmitter chat(ChatRequest chatRequest) {
        return sseChat(chatRequest);
    }


    /**
     * 创建或获取聊天内存实例（缓存机制）
     * 同一个会话ID会返回同一个内存实例，避免重复创建和消息丢失
     *
     * @param memoryId 内存ID（会话ID）
     * @return MessageWindowChatMemory实例
     */
    private MessageWindowChatMemory createChatMemory(Object memoryId) {
        // 先从缓存中获取
        return memoryCache.computeIfAbsent(memoryId, key -> {
            try {
                PersistentChatMemoryStore store = new PersistentChatMemoryStore(chatMessageService);
                return MessageWindowChatMemory.builder()
                    .id(memoryId)
                    .maxMessages(DEFAULT_MAX_MESSAGES)
                    .chatMemoryStore(store)
                    .build();
            } catch (Exception e) {
                log.warn("创建聊天内存失败: {}", e.getMessage());
                return null;
            }
        });
    }


    /**
     * 构建上下文消息列表
     * 消息顺序：历史消息 → 当前用户消息（确保 AI 正确理解对话上下文）
     *
     * @param chatRequest 聊天请求
     * @return 上下文消息列表
     */
    private List<ChatMessage> buildContextMessages(ChatRequest chatRequest) {
        List<ChatMessage> messages = new ArrayList<>();

        // 1. 初始化当前用户消息
        UserMessage userMessage = UserMessage.userMessage(chatRequest.getContent());

        // 2. 知识库检索增强 (RAG)
        if (chatRequest.getKnowledgeId() != null) {
            KnowledgeInfoVo knowledgeInfoVo = knowledgeInfoService.queryById(Long.valueOf(chatRequest.getKnowledgeId()));
            if (knowledgeInfoVo != null) {
                ChatModelVo chatModel = chatModelService.selectModelByName(knowledgeInfoVo.getEmbeddingModel());
                if (chatModel != null) {
                    log.info("执行高级 RAG 流程: kid={}", chatRequest.getKnowledgeId());

                    // 构建自定义检索器
                    CustomVectorRetriever retriever = new CustomVectorRetriever(
                            knowledgeRetrievalService, knowledgeInfoVo, chatModel);

                    // 构建增强流水线
                    RetrievalAugmentor augmentor = DefaultRetrievalAugmentor.builder()
                            .contentRetriever(retriever)
                            .build();

                    // 执行增强：编织上下文到 UserMessage
                    Metadata metadata = Metadata.from(userMessage, chatRequest.getSessionId(), new ArrayList<>());
                    AugmentationRequest augmentationRequest = new AugmentationRequest(userMessage, metadata);
                    AugmentationResult result = augmentor.augment(augmentationRequest);

                    ChatMessage augmented = result.chatMessage();
                    if (augmented instanceof UserMessage) {
                        userMessage = (UserMessage) augmented;
                        log.debug("RAG 增强完成，UserMessage 已注入背景知识");
                    }
                }
            }
        }

        // 3. 从数据库查询历史对话消息（放在前面）
        if (chatRequest.getSessionId() != null) {
            MessageWindowChatMemory memory = createChatMemory(chatRequest.getSessionId());
            if (memory != null) {
                List<ChatMessage> historicalMessages = memory.messages();
                if (historicalMessages != null && !historicalMessages.isEmpty()) {
                    messages.addAll(historicalMessages);
                    log.debug("已加载 {} 条历史消息用于会话 {}", historicalMessages.size(), chatRequest.getSessionId());
                }
            }
        }

        // 4. 添加经过增强的用户消息（放在最后）
        messages.add(userMessage);

        return messages;
    }

    /**
     * 构建向量查询参数
     */
    private QueryVectorBo buildQueryVectorBo(ChatRequest chatRequest, KnowledgeInfoVo knowledgeInfoVo,
                                             ChatModelVo chatModel) {
        QueryVectorBo queryVectorBo = new QueryVectorBo();
        queryVectorBo.setQuery(chatRequest.getContent());
        queryVectorBo.setKid(chatRequest.getKnowledgeId());
        queryVectorBo.setApiKey(chatModel.getApiKey());
        queryVectorBo.setBaseUrl(chatModel.getApiHost());
        queryVectorBo.setVectorModelName(knowledgeInfoVo.getVectorModel());
        queryVectorBo.setEmbeddingModelName(knowledgeInfoVo.getEmbeddingModel());
        queryVectorBo.setMaxResults(knowledgeInfoVo.getRetrieveLimit());

        // 设置重排序参数
        queryVectorBo.setEnableRerank(knowledgeInfoVo.getEnableRerank() != null && knowledgeInfoVo.getEnableRerank() == 1);
        queryVectorBo.setRerankModelName(knowledgeInfoVo.getRerankModel());
        queryVectorBo.setRerankTopN(knowledgeInfoVo.getRerankTopN());
        queryVectorBo.setRerankScoreThreshold(knowledgeInfoVo.getRerankScoreThreshold());

        return queryVectorBo;
    }

    /**
     * 创建标准的响应处理器
     *
     * @param userId      用户ID
     * @param tokenValue  会话令牌
     * @return 标准的流式响应处理器
     */
    protected StreamingChatResponseHandler createResponseHandler(Long userId, String tokenValue,ChatRequest chatRequest) {
        return new StreamingChatResponseHandler() {

            private final StringBuilder messageBuffer = new StringBuilder();

            @SneakyThrows
            @Override
            public void onPartialResponse(String partialResponse) {
                // 将消息片段追加到缓冲区
                messageBuffer.append(partialResponse);

                // 实时发送内容事件到客户端
                SseMessageUtils.sendContent(userId, partialResponse);
                log.debug("收到消息片段: {}",  partialResponse);
            }

            @Override
            public void onCompleteResponse(ChatResponse completeResponse) {
                try {
                    // 发送完成事件
                    SseMessageUtils.sendDone(userId);

                    // 消息流完成，保存消息到数据库和内存
                    String fullMessage = messageBuffer.toString();

                    if (fullMessage.isEmpty()) {
                          log.warn("接收到空消息");
                    } else {
                        // 提取 token 消耗数据
                        Long totalTokens = 0L;
                        if (completeResponse != null && completeResponse.tokenUsage() != null) {
                            totalTokens = Long.valueOf(completeResponse.tokenUsage().totalTokenCount());
                        }
                        // 保存助手回复消息 (传入实际 the totalTokens)
                        Long sessionIdLong = getOrCreateSessionId(userId, chatRequest);
                        chatMessageService.saveChatMessage(userId, sessionIdLong, fullMessage, RoleType.ASSISTANT.getName(), chatRequest.getModel(), totalTokens);

                        // 按 1 积分 = 200 Tokens 扣除用户积分
                        if (totalTokens != null && totalTokens > 0) {
                            String conversationId = sessionIdLong != null ? String.valueOf(sessionIdLong) : chatRequest.getSessionId();
                            log.info("扣除积分: userId={}, tokens={}, model={}, sessionId={}", userId, totalTokens, chatRequest.getModel(), conversationId);
                            pointsService.deductChatPoints(userId, totalTokens, chatRequest.getModel(), conversationId);
                        }
                    }

                    // 关闭SSE连接
                    SseMessageUtils.completeConnection(userId, tokenValue);
                     log.info("消息结束，已保存到数据库");
                } catch (Exception e) {
                      log.error("完成响应时出错: {}", e.getMessage(), e);
                }
            }

            @Override
            public void onError(Throwable error) {
                try {
                    // 发送错误事件
                    SseMessageUtils.sendError(userId, error.getMessage());
                    log.error("流式响应错误: {}", error.getMessage());
                    // 发送 done 信号并优雅断开连接以解除前端按钮的加载（转圈）状态
                    SseMessageUtils.sendDone(userId);
                    SseMessageUtils.completeConnection(userId, tokenValue);
                } catch (Exception ignore) {}
            }
        };
    }

    /**
     * 创建组合响应处理器 - 同时发送到 SSE 和外部 handler
     *
     * @param userId          用户ID
     * @param tokenValue      会话令牌
     * @param externalHandler 外部响应处理器（可为 null）
     * @return 组合的流式响应处理器
     */
    protected StreamingChatResponseHandler createCombinedHandler(Long userId, String tokenValue,
                                                                  StreamingChatResponseHandler externalHandler) {
        return new StreamingChatResponseHandler() {

            private final StringBuilder messageBuffer = new StringBuilder();

            @SneakyThrows
            @Override
            public void onPartialResponse(String partialResponse) {
                // 1. 追加到缓冲区
                messageBuffer.append(partialResponse);

                // 2. 发送内容事件到 SSE（前端可通过 SSE 监听）
                SseMessageUtils.sendContent(userId, partialResponse);

                // 3. 转发给外部 handler（Workflow 等模块可处理）
                if (externalHandler != null) {
                    externalHandler.onPartialResponse(partialResponse);
                }
            }

            @Override
            public void onCompleteResponse(ChatResponse completeResponse) {
                try {
                    // 1. 发送完成事件
                    SseMessageUtils.sendDone(userId);

                    // 2. 关闭 SSE 连接
                    SseMessageUtils.completeConnection(userId, tokenValue);

                    // 3. 转发给外部 handler
                    if (externalHandler != null) {
                        externalHandler.onCompleteResponse(completeResponse);
                    }
                } catch (Exception e) {
                    log.error("完成响应时出错: {}", e.getMessage(), e);
                }
            }

            @Override
            public void onError(Throwable error) {
                // 发送错误事件
                SseMessageUtils.sendError(userId, error.getMessage());
                log.error("流式响应错误: {}", error.getMessage(), error);

                // 转发给外部 handler
                if (externalHandler != null) {
                    externalHandler.onError(error);
                }
            }
        };
    }

    /**
     * 获取或自动创建/复用有效会话 ID
     */
    private Long getOrCreateSessionId(Long userId, ChatRequest chatRequest) {
        String sessionIdStr = chatRequest.getSessionId();
        // 1. 校验纯数字 ID，排除 null、空串及 local_ 等临时前缀
        if (StringUtils.isNotBlank(sessionIdStr) && StringUtils.isNumeric(sessionIdStr)) {
            try {
                Long sid = Long.valueOf(sessionIdStr);
                ChatSessionVo sessionVo = chatSessionService.queryById(sid);
                if (sessionVo != null) {
                    return sid;
                }
            } catch (Exception ignore) {}
        }

        // 2. 自动为该临时会话或新请求创建对应的 ChatSession 记录
        try {
            ChatSessionBo sessionBo = new ChatSessionBo();
            sessionBo.setUserId(userId);
            String content = chatRequest.getContent();
            String title = StringUtils.isNotBlank(chatRequest.getSessionName())
                    ? chatRequest.getSessionName()
                    : (StringUtils.isNotBlank(content)
                            ? (content.length() > 15 ? content.substring(0, 15) + "..." : content)
                            : "新对话");
            sessionBo.setSessionTitle(title);
            Boolean ok = chatSessionService.insertByBo(sessionBo);
            if (Boolean.TRUE.equals(ok) && sessionBo.getId() != null) {
                Long newSessionId = sessionBo.getId();
                chatRequest.setSessionId(String.valueOf(newSessionId));
                log.info("用户 [{}] 请求缺失有效 SessionId，成功自动创建独立新会话 ID: {}", userId, newSessionId);
                return newSessionId;
            }
        } catch (Exception e) {
            log.error("自动创建会话记录失败: {}", e.getMessage(), e);
        }
        return null;
    }
}

