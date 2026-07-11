# 📋 Xinba AI 后端接入 Dify 平台及 PC 后台配置开发实施计划书

本文档是将 Dify 平台作为一个独立的“模型供应商 (ChatProvider)”，无缝集成进原有的 `xinba-chat` 多厂商大模型路由体系中的具体实施指南。

本阶段**暂时不涉及任何微信小程序开发、微信登录、以及微信支付/赞赏逻辑**，仅专注于**后端适配器开发**及 **PC 管理端的前端模型配置放行**。

---

## 一、 开发核心原则：系统解耦与适配器设计

为了保证系统原有的 Spring AI / LangChain4j 其他厂商模型不受任何影响，我们将通过“手写适配器模式”来集成 Dify。
1. **原有大模型路由零破坏**：原有 `xinba-chat` 模块中基于 LangChain4j 的 `ChatController.java` 等后台大模型、知识库、MCP 工具链相关代码**完全保持原样，不作任何改动**。
2. **手写 LangChain4j 适配器**：单独实现一个 `DifyStreamingChatModel`，使其实现 `StreamingChatModel` 接口，以便它可以直接融入原有的多模型工厂（`ChatServiceFactory`）中，零摩擦兼容原有的 SSE 流泵送。
3. **前端模型管理适配**：修改前端的表单限制，允许在供应商为 `dify` 时显示和保存 API 地址及 API Key。

---

## 二、 第一阶段：后端 Dify 专属适配器与服务类开发 (独立新增)

### 1. 扩展模型厂商枚举项 [ChatModeType.java](file:///Users/dongze/Downloads/ai-root/xinba-ai-main/xinba-modules/xinba-chat/src/main/java/com/xinba/enums/ChatModeType.java)
*   在 `ChatModeType` 枚举中新增 Dify 厂商代码：
    ```java
    DIFY("dify", "Dify AI应用平台")
    ```

### 2. 开发 Dify 流式模型适配器 [DifyStreamingChatModel.java](file:///Users/dongze/Downloads/ai-root/xinba-ai-main/xinba-modules/xinba-chat/src/main/java/com/xinba/service/chat/impl/provider/DifyStreamingChatModel.java)
*   **核心原理**：实现 LangChain4j 的 `StreamingChatModel` 接口。
*   **接口映射与流中转**：
    1.  在 `chat(List<ChatMessage> messages, StreamingChatResponseHandler handler)` 方法中，获取最后一条 `UserMessage` 的内容作为 Dify 的 `query` 提问。
    2.  使用 OkHttpClient 发起对 Dify `/v1/chat-messages` 接口的异步流式（SSE）请求。
    3.  实时监听 Dify 响应事件，将 Dify 的文本片段转换为 LangChain4j 兼容的 `ChatResponse` / `AiMessage`，通过回调函数 `handler.onNext(token)` 泵送回系统原本 of SSE 监听链条中，最终自然渲染在前端打字机上。

### 3. 开发 Dify 聊天服务实现类 [DifyChatServiceImpl.java](file:///Users/dongze/Downloads/ai-root/xinba-ai-main/xinba-modules/xinba-chat/src/main/java/com/xinba/service/chat/impl/DifyChatServiceImpl.java)
*   实现 `AbstractChatService` 接口。
*   在 `getProviderName()` 中返回 `"dify"`。
*   在 `buildStreamingChatModel(chatModelVo, chatRequest)` 中：
    *   通过 `chatModelVo` 的 `apiHost` 和 `apiKey`，实例化并返回我们手写的 `DifyStreamingChatModel` 适配器实例。

---

## 三、 第二阶段：会话记忆与会话 ID 映射打通

为使 Dify 的云端上下文记忆与项目原有的“历史会话”产生化学反应：

1.  **Dify 会话映射**：
    *   在 `DifyStreamingChatModel` 调用 Dify 时，在请求体中带上当前会话的 `conversation_id`（若有）。
2.  **自动更新会话 ID**：
    *   在接收到 Dify `/v1/chat-messages` 响应的第一帧（包含 Dify 侧生成的 `conversation_id`）后，如果本地 `chat_session` 中的 `conversation_id` 为空，则异步执行一条更新 SQL，将该 Dify 会话 ID 绑定到若依的本地会话记录中。
    *   这样，后续的聊天就能自动带上该 ID，完美打通 Dify 平台上的多轮上下文记忆。

---

## 四、 第三阶段：管理前端 `web-antd` 联动配置开发

解决在“模型管理”中新增模型时没有填写请求地址和密钥的界面问题。

### 1. 修改模型配置表单页面 [model-modal.vue](file:///Users/dongze/Downloads/ai-root/xinba-admin-main/apps/web-antd/src/views/chat/model/model-modal.vue)
*   **联动条件修改**：
    In 模型供应商选择 `dify` 时，利用 `v-if` 同步放行并展示 **“请求地址”** 和 **“密钥”** 输入框，供用户输入 Dify 平台的 API URL 路径（如 `https://api.dify.ai/v1`）以及以 `app-` 开头的 Dify 密钥。
    ```vue
    <!-- 修改 v-if 范围，允许当供应商为 dify 时展示请求地址 -->
    <Col v-if="formData.providerCode === 'custom_api' || formData.providerCode === 'dify'" :span="12">
      <FormItem label="请求地址" v-bind="validateInfos.apiHost">
        <Input v-model:value="formData.apiHost" :placeholder="$t('ui.formRules.required')" />
      </FormItem>
    </Col>
    ```

---

## 五、 第四阶段：验证与联调方案

1.  **配置验证**：在 PC 后台“系统模型”中新增一个 `dify` 厂商模型，填入您真实的 Dify 平台接口 URL 和 `app-` 密钥，点击保存。
2.  **功能联调**：在前台测试对话，观察控制台输出，确认 `ChatServiceFacade` 成功识别 `dify` 厂商并完成路由。
3.  **流式正常响应**：验证前端打字机正常工作，流式 SSE 数据不发生丢失且无 404 错误。
