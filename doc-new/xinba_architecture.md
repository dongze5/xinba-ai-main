# 🚀 Xinba AI 核心系统架构说明文档

当前系统采用了非常标准的大型 Spring Boot 多模块化（Maven Multi-Module）架构设计，脱胎于企业级底层框架，并在其上扩展了丰富的 AI 特色功能。

以下是项目中各个主要目录和模块的作用解析：

## 1. `xinba-admin` (核心启动引擎)
**作用**：整个后端项目的**总入口**。
- 它是包含 `XinbaAIApplication.java` (主启动类) 的模块。
- 负责将所有的组件、业务模块打包组装在一起。
- 存放了项目核心的配置文件（如 `application.yml`、`application-dev.yml` 等）和总部的启动日志配置。

## 2. `xinba-modules` (核心业务模块群)
这是整个项目的**业务心脏**，所有的产品功能都在这里实现：
- **`xinba-system` (系统基石)**：负责管理系统底层最重要的数据，包括用户管理、角色权限、部门、字典、系统配置、多租户（Tenant）体系以及各类系统日志。
- **`xinba-chat` (AI 对话枢纽)**：AI 对话的核心业务层。主要负责对接各家大模型接口、维护用户的对话历史（Session/Message）、知识库管理以及 MCP (Model Context Protocol) 插件调用的业务逻辑。
- **`xinba-aiflow` (AI 智能体编排)**：专门用于 AI Agent (智能体) 或者是复杂 Prompt 工作流节点编排的执行引擎业务模块。
- **`xinba-workflow` (传统审批工作流)**：负责处理传统的 OA 类审批流程引擎集成，如审批单流转、请假、合同审核等工作流生命周期。
- **`xinba-generator` (代码生成器)**：一套强大的研发辅助工具，可以一键根据数据库表结构自动生成对应的增删改查前端页面、后端 Controller 以及 Mybatis 映射文件。

## 3. `xinba-extend` (分布式扩展服务)
用于支撑整个系统在分布式环境下高可用运行的**外围基建服务**：
- **`xinba-monitor-admin` (服务监控大屏)**：集成了 Spring Boot Admin，提供一个可视化的 Web 页面用来监控主程序的健康状态、内存占用、实时日志和在线 Bean。
- **`xinba-snailjob-server` (分布式调度中心)**：集成了 SnailJob (或类似的分布式任务调度框架)，负责集中管理和派发系统里的定时任务（比如定时清理缓存、定时同步数据等）。

## 4. `xinba-common` (公共组件弹药库)
这是系统中最庞大的底层技术栈集合，**不包含具体业务**，全方位为上层业务提供“开箱即用”的技术能力：
> **核心工具**
> - **`xinba-common-core`**：系统最底层的核心工具包（全局异常处理、基本数据响应实体、常量定义）。
> - **`xinba-common-web`**：Web 请求处理基建（如过滤器、拦截器、XSS 防护、跨域配置）。
> 
> **数据与缓存**
> - **`xinba-common-mybatis`**：封装了 MyBatis-Plus 的核心配置（包括数据自动填充、分页插件、多租户插件）。
> - **`xinba-common-redis`**：基于 Redisson 封装的高级 Redis 操作工具库（含分布式锁实现）。
> 
> **安全与认证**
> - **`xinba-common-satoken`**：集成了极其轻量且强大的 Sa-Token 权限框架，负责登录认证和权限拦截。
> - **`xinba-common-security`** / **`sensitive`** / **`encrypt`**：数据安全三剑客（接口鉴权注解、脱敏显示、数据库字段加密存储）。
> 
> **通信与外部集成**
> - **`xinba-common-oss`**：对象存储组件，兼容 S3 协议（如 MinIO、阿里云 OSS），负责处理文件的上传与下载。
> - **`xinba-common-social`**：集成 JustAuth 的第三方社交登录组件（后续我们要做的微信小程序登录就会跟它联动）。
> - **`xinba-common-sse`** / **`websocket`**：服务器长链接推送技术组件，特别适合 AI 对话时的打字机“流式响应”输出。
> - **`xinba-common-sms`** / **`mail`**：提供通用的短信和邮件发送能力封装。
> 
> **其他增强功能**
> - **`xinba-common-log`**：自动记录业务操作日志的切面工具。
> - **`xinba-common-excel`**：基于 EasyExcel 封装的高性能 Excel 导入导出工具。
> - **`xinba-common-idempotent`**：接口防重复提交（幂等性）校验组件。
> - **`xinba-common-ratelimiter`**：基于 Redis 的接口限流控制组件。
