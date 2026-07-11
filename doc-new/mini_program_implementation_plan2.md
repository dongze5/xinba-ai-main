# 📋 Xinba AI 微信小程序实施与开发计划书

本文档是 Xinba AI 微信小程序从底层重构、数据库设计到 Dify 代理计费中转接口落地的具体开发实施计划书。

---

## 一、 开发核心原则：手术式隔离开发

为了保证系统的健壮性和可维护性，本次小程序的开发遵循以下底线：
1. **原有 AI 体系零修改**：原有 `xinba-chat` 模块中基于 LangChain4j 的 `ChatController.java` 等后台大模型、知识库、MCP 工具链相关代码**完全保持原样，不作任何改动**。
2. **原生 `SysUser` 零修改**：用户的 AI 算力资产完全隔离，取消在 `SysUser.java` 实体类中直接增加算力字段的做法。采用独立的 `ai_user_wallet` 资产表，仅通过 `user_id` 在物理上关联，保护若依原生的用户、权限与多租户隔离体系。
3. **独立路由隔离**：小程序端的所有 API 统一挂载在独立的路由前缀下（如 `/api/mini/...`），与 PC 管理后台彻底解耦。

---

## 二、 拟引入的第三方依赖库及 SDK

### 1. 后端依赖 (Java Maven)
在开发前需确认在后端父/子模块 `pom.xml` 中引入如下依赖项：
*   **Dify 官方 Java 客户端**：用于封装与 Dify 后台的连接。
*   **WxJava 微信小程序 SDK**（`weixin-java-miniapp`）：解析微信 `code2Session` 静默登录、用户手机号解密（`getPhoneNumber`）、以及调用微信内容安全审查（`msgSecCheck`）。
*   **WxJava 微信支付 SDK**（`weixin-java-pay`）：负责 JSAPI 小程序下单、微信支付异步回调通知解析与验签、主动对账查单等。

### 2. 前端小程序依赖 (npm)
在前端项目 `unibest-app` 中使用：
*   `alova` + `@alova/adapter-uniapp`（常规接口请求框架）。
*   `z-paging`（高性能下拉刷新及分页滚动组件）。
*   微信官方同声传译插件（语音文字互转）。

---

## 三、 后端 Dify 代理中转与计费网关设计

为了实现高并发防超卖和弱网断线情况下的算力保护，设计了小程序专用 Dify 流式代理中转网关：

### 1. 核心流程时序
1. **请求到达**：小程序向 `/api/mini/dify/chat` 发起 POST 请求，携带提问内容及绑定的智能体代码（`agentCode`）。
2. **频率防刷与初筛**：通过 Redis 限制单个用户提问频率（限制为 1s 1次）；本地通过 DFA 敏感词前置初筛，直接拦截明显违规。
3. **并发预扣**：在查询用户算力充足后，使用乐观锁预先扣除 2000 算力（`FROZEN_TOKENS`），防止多线程并发请求造成超卖。
4. **异步流读取与泵送**：异步开启 Dify Client 的 SSE 流式读取，后端读取到数据后实时以 SSE 格式转发至前端。流传输过程中使用滑窗检测审查生成内容。
5. **客户端断线物理掐断**：通过 `SseEmitter` 的监听器，若检测到小程序端断线（用户点击停止生成、或中途掉网），后端**立刻物理取消正在调用的 Dify API 请求**，强断大模型推理，节省算力。
6. **多退少补精算**：
   * 若流正常结束，获取 Dify 最后的 `message_end` 中的实际 Token 消耗（`total_tokens`），在 finally 块中进行**多退少补**，并写入算力变动流水。
   * 若流中途异常中断，预扣的 2000 Tokens **不退还**，作为防薅羊毛保底，弥补此前已经消耗的大模型成本。

---

## 四、 拟修改/新增的文件清单

### 1. 数据库与实体层
*   `[NEW]` `01_ai_program_tables.sql`：包含 `ai_user_wallet`（AI钱包表）、`ai_tokens_record`（算力流水表）、`sys_recharge_order`（支付订单表）的建表脚本。
*   `[NEW]` `AiUserWallet.java`：AI 钱包映射实体类，集成若依 `TenantEntity` 实现多租户隔离。
*   `[NEW]` `AiTokensRecord.java`：流水映射实体。
*   `[NEW]` `SysRechargeOrder.java`：充值订单映射实体。

### 2. 小程序专属中转与业务层
*   `[NEW]` `DifyMiniChatController.java`：对外提供 `/api/mini/dify/chat` 接口，负责鉴权、防刷及敏感词初筛。
*   `[NEW]` `IDifyMiniChatService.java` & `DifyMiniChatServiceImpl.java`：承载核心流式代理转发、客户端断网监听物理掐断、乐观锁结算精算计费及滑窗内容过滤。

### 3. 小程序静默登录与微信支付模块
*   `[NEW]` `WxAuthController.java`：提供小程序登录接口 `/api/mini/auth/login`，负责解析 OpenID、静默注册用户并初始化算力钱包。
*   `[NEW]` `WxPayController.java`：包含下单支付与回调验签。编写定时任务，每 5 分钟轮询一次待支付订单，主动查单补偿，杜绝网络异常掉单。

### 4. 前端页面原型 (unibest-app)
*   `[NEW]` `pages/chat/index.vue`：聊天房间，使用原生 `uni.request` 实现 chunked 流式打字机效果及“停止生成”按钮。
*   `[MODIFY]` `pages/index/index.vue`：重构小程序首页，实现角色推荐、双模态输入框及提审授权阻断。
