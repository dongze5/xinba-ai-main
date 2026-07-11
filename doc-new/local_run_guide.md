# Xinba AI 本地运行与开发部署指南

本指南将帮助您在本地环境（尤其是 Mac 系统）配置并运行 **Xinba AI** 平台项目。

---

## 1. 运行环境准备

在开始运行之前，请确保您的本地开发环境已安装并启动以下软件及中间件：

| 依赖组件 | 推荐版本 | 说明 |
| :--- | :--- | :--- |
| **JDK** | Java 17 | 本项目后端使用 Spring Boot 3.5.8，推荐使用 JDK 17 进行编译 and 运行。 |
| **Maven** | 3.8.x 及以上 | 用于后端模块的依赖管理与项目编译。 |
| **MySQL** | 8.0.x | 核心关系型数据库，存储系统配置、用户和聊天策略等。 |
| **Redis** | 6.x / 7.x | 缓存、会话管理以及 Sa-Token 的底层存储依赖。 |
| **Node.js** | 18.x / 20.x | 本地运行前端项目所需环境（建议搭配 `pnpm`）。 |
| **Milvus** (可选) | 2.x | 默认激活的 AI 向量数据库（用于本地 RAG 知识库功能）。 |

---

## 2. 数据库初始化

1. **创建数据库**：
   登录您的 MySQL 数据库，创建一个字符集为 `utf8mb4`，排序规则为 `utf8mb4_general_ci` 的空数据库，库名为 `xinba-ai`。
   ```sql
   CREATE DATABASE `xinba-ai` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
   ```

2. **导入初始化数据**：
   项目自带了数据库初始化的 SQL 脚本。您可以在项目根目录的以下路径找到它：
   * **项目相对路径**：`docs/script/sql/xinba-ai-v3_mysql8.sql`
   * **本地绝对路径**：[docs/script/sql/xinba-ai-v3_mysql8.sql](file:///Users/dongze/Downloads/ai-root/xinba-ai-main/docs/script/sql/xinba-ai-v3_mysql8.sql)

---

## 3. 后端配置调整 (Mac 适配)

配置主要存放在 `xinba-admin` 模块下的本地开发环境配置文件中：
[application-dev.yml](file:///Users/dongze/Downloads/ai-root/xinba-ai-main/xinba-admin/src/main/resources/application-dev.yml)

### 3.1. 数据库与 Redis 配置
请根据您的本地环境修改连接地址、端口和密码：
```yaml
# 数据源配置
spring:
  datasource:
    dynamic:
      datasource:
        master:
          url: jdbc:mysql://127.0.0.1:3306/xinba-ai?useUnicode=true&characterEncoding=utf8&...
          username: root  # 您的 MySQL 用户名
          password: root  # 您的 MySQL 密码

# Redis 单机配置
spring.data:
  redis:
    host: localhost
    port: 6379
    database: 0
    # password: 123456 # 若有密码请取消注释并填写
```

### 3.2. Mac 路径兼容性修改 (⚠️ 重要)
在 `application-dev.yml` 的第 23 行（以及第 92 行）中，默认的文件上传路径配置为 Windows 路径：
```yaml
sys:
  upload:
    path: D:\\DownLoad
```
**在 Mac 下运行，请将其修改为 Unix 格式的绝对路径**（例如个人下载目录下的某个子文件夹）：
```yaml
sys:
  upload:
    path: /Users/你的用户名/Downloads/xinba-upload
```
> [!IMPORTANT]
> 若不修改该路径，当系统触发上传头像、导入文件或生成知识库文档时，会因路径不存在且无盘符而抛出 `IOException`。

---

## 4. 后端启动步骤

1. **加载并编译 Maven 依赖**：
   在 IDE (如 IntelliJ IDEA) 中打开根目录的 [pom.xml](file:///Users/dongze/Downloads/ai-root/xinba-ai-main/pom.xml)。
   等待 Maven 依赖完全下载后，在项目根目录下或 IDE 终端运行编译命令以确保依赖树生成完整：
   ```bash
   mvn clean install -DskipTests
   ```

2. **启动主程序**：
   定位到 `xinba-admin` 模块下的启动类 [XinbaAIApplication.java](file:///Users/dongze/Downloads/ai-root/xinba-ai-main/xinba-admin/src/main/java/com/xinba/XinbaAIApplication.java)。
   直接在 IDE 中右键选择 `Debug` 或 `Run` 启动。

3. **验证后端**：
   - 后端 API 默认运行端口为：`6039`
   - 启动成功后，可在浏览器中打开接口文档：[http://localhost:6039/swagger-ui.html](http://localhost:6039/swagger-ui.html) 验证后端是否正常运行。

4. **启动服务监控中心 (可选)**：
   - 定位并运行 `xinba-extend/xinba-monitor-admin` 模块的主启动类 `XinbaMonitorApplication.java`。
   - 运行端口：`9090`，可通过访问 [http://localhost:9090](http://localhost:9090) 验证。

5. **启动任务调度中心 (可选)**：
   - 确保 `xinba-extend/xinba-snailjob-server` 模块下的 `application-dev.yml` 中的数据库配置正确无误。
   - 定位并运行该模块的主启动类 `XinbaSnailJobApplication.java`。
   - 运行端口：`8800`，可通过访问 [http://localhost:8800/snail-job](http://localhost:8800/snail-job) 验证。

---

## 5. 默认系统账号

项目初始化完毕后，您可以使用以下内置的账户登录系统：

### 5.1. 管理后台账号 (用于管理端前端)
该账户用于登录后台系统，进行大模型、向量库、权限及工作流管理。
* **用户名**：`admin`
* **密  码**：`admin123`

### 5.2. 普通测试账号 (用于用户端/员工端)
该账户用于登录聊天前端，体验大模型对话、知识库检索等业务。
* **用户名**：`test` （本部门及以下权限） / `test1` （仅个人权限）
* **密  码**：`666666`

### 5.3. 服务监控中心账号 (Admin)
* **用户名**：`xinba`
* **密  码**：`123456`
* **默认地址**：[http://localhost:9090](http://localhost:9090)

### 5.4. 任务调度中心账号 (SnailJob)
* **用户名**：`admin`
* **密  码**：`admin`
* **默认地址**：[http://localhost:8800/snail-job](http://localhost:8800/snail-job)

---

## 6. 前端克隆与运行

本仓库为**纯后端代码**。Xinba AI 项目包含两个独立的前端项目，您需要分别将它们克隆到本地独立运行。

### 5.1. 🎨 用户端前端 (提供 AI 聊天、知识库等交互)
* **仓库地址**：[https://github.com/ageerle/xinba-web](https://github.com/ageerle/xinba-web)
* **运行步骤**：
  ```bash
  # 1. 克隆代码
  git clone https://github.com/ageerle/xinba-web.git
  cd xinba-web

  # 2. 安装依赖 (推荐 pnpm)
  pnpm install

  # 3. 本地开发运行
  pnpm dev
  ```
* **代理配置**：
  检查 `.env.development` 文件，确认 `VITE_APP_BASE_API` 指向您的本地后端：`http://localhost:6039`。

### 5.2. 🛠️ 管理后台前端 (用于用户、菜单、配置、工作流管理等)
* **仓库地址**：[https://github.com/ageerle/xinba-admin](https://github.com/ageerle/xinba-admin)
* **运行步骤**：
  ```bash
  # 1. 克隆代码
  git clone https://github.com/ageerle/xinba-admin.git
  cd xinba-admin

  # 2. 安装依赖
  pnpm install

  # 3. 本地开发运行
  pnpm dev
  ```

---

## 7. 向量数据库配置 (可选，AI 核心功能)

如果您要使用本地知识库 (RAG) 等向量检索服务：
1. 项目默认使用 **Milvus** 向量库（见 [application.yml](file:///Users/dongze/Downloads/ai-root/xinba-ai-main/xinba-admin/src/main/resources/application.yml#L299) ）。
2. 请使用 Docker 在本地启动 Milvus：
   ```bash
   # 您可以使用 docs/script/docker/docker-compose.yml 里的 milvus 服务单独启动
   docker-compose up -d milvus
   ```
3. 若您未安装 Milvus 且希望快速运行，可在 `application.yml` 中将向量库切换为其它支持的类型，如 `weaviate` 或 `qdrant`，或在需要时关闭对应业务。

---

## 8. 监控与任务调度中心菜单内联 Iframe 配置指南

若在非本地开发环境（如多机部署或局域网 IP 访问）下，侧边栏内置菜单的 `Admin监控` 和 `任务调度中心` 点击出现 404 或加载空白，是因为前端 iframe 地址硬编码了 `localhost`。

请在 **“系统管理 ➡️ 菜单管理”** 中修改对应菜单以实现动态内联：

### 8.1. 配置内嵌模式 (Iframe 窗口内正常打开)
*   **是否外链**：选择 **`否`** （必须选否，才能启用内嵌组件）。
*   **组件路径**：**清空此栏**（使其保持完全空白，后端会自动识别为 `InnerLink` 组件）。
*   **路由地址**：填写您微服务实际运行的完整监控大屏地址（例如：`http://您的服务器IP:9090/admin` 或 `http://您的服务器IP:8800/snail-job`）。
*   **是否缓存**：选择 **`否`**。
