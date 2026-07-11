# Xinba AI 平台项目开发流程指南

本指南详细介绍了在 **Xinba AI** 平台（Spring Boot 3 + MyBatis-Plus + Sa-Token）中开发一个新功能、开放新接口的标准流程、最佳实践与核心规范。

---

## 1. 技术栈总览

| 模块分工 | 技术栈 / 框架 | 端口 / 地址 | 关键说明 |
| :--- | :--- | :--- | :--- |
| **后端 API 服务** | Spring Boot 3.5.x + MyBatis-Plus + Redis | `6039` | 核心业务服务，包括租户、权限、大模型接口路由与知识库 RAG |
| **管理后台前端** | Vben Admin 5.x + Vue 3 + Ant Design Vue | `5666` | 供管理员配置大模型、限额、权限及工作流（对应 `xinba-admin-main`） |
| **网页用户端** | Vue 3 + Element Plus | `5173` | 供普通用户进行 AI 聊天对话、应用交互及知识库检索（对应 `xinba-web-main`） |
| **移动客户端** | Uni-app + TypeScript + Tailwind CSS | H5 / 小程序 | 提供移动端 AI 体验（对应 `unibest-app`） |

---

## 2. 标准功能开发与代码生成流程

若依系统提供了全自动的**代码生成器**，能帮助您一键生成从数据库到前端 Vben 的所有基础代码。

### 2.1. 数据库建表规范 (DDL)
在 MySQL 数据库中设计表时，为了使若依的**多租户隔离**、**数据权限**和**审计机制**自动生效，建表必须包含以下通用字段：
```sql
CREATE TABLE `sys_demo` (
  `id` bigint(20) NOT NULL COMMENT '主键',
  `name` varchar(100) DEFAULT NULL COMMENT '演示名称',
  -- 核心通用审计与隔离字段 --
  `tenant_id` varchar(20) DEFAULT '000000' COMMENT '租户编号',
  `create_dept` bigint(20) DEFAULT NULL COMMENT '创建部门',
  `create_by` bigint(20) DEFAULT NULL COMMENT '创建者',
  `create_time` datetime DEFAULT NULL COMMENT '创建时间',
  `update_by` bigint(20) DEFAULT NULL COMMENT '更新者',
  `update_time` datetime DEFAULT NULL COMMENT '更新时间',
  `del_flag` char(1) DEFAULT '0' COMMENT '删除标志（0存在 1删除）',
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='演示业务表';
```

### 2.2. 使用后台“代码生成”一键开发
1. **导入表**：登录管理后台 ➡️ **系统工具 ➡️ 代码生成**，点击“导入”，选择您刚刚在 MySQL 创建的表。
2. **编辑配置**：点击该表右侧的“编辑”，在“生成信息”中选择对应的 Java 包路径、模块名，前端类型选择 **`vben5`**。
3. **下载生成包**：保存并点击“生成代码”下载 Zip 压缩包，解压后包含以下四个文件/文件夹：
   * 📄 **`demoMenu.sql`**：菜单与按钮的数据库初始化权限数据。
   * 📂 **`main`**：后端代码（含有 Controller, Service, Mapper, XML等）。
   * 📂 **`vben5`**：管理端前端代码（含有 views 和 api 文件）。
   * 📂 **`vue`**：老版 Element 前端代码（在当前 Vben 项目中**直接忽略**即可）。

### 2.3. 生成物拷贝合并规范

| 生成物名称 | 目标项目路径 | 说明 |
| :--- | :--- | :--- |
| **`demoMenu.sql`** | 导入至 MySQL 的 `xinba-ai` 数据库 | 直接在 Navicat 中运行该 SQL，向菜单表 `sys_menu` 插入数据。 |
| **`main/java/`** | `xinba-ai-main/xinba-modules/xinba-system/src/main/java/` | 直接合并覆盖。包含 Java 实体类、Mapper接口、Service实现类以及 Controller。 |
| **`main/resources/`** | `xinba-ai-main/xinba-modules/xinba-system/src/main/resources/` | 合并覆盖。主要是 MyBatis 的 Mapper XML 映射文件。 |
| **`vben5/`** | `xinba-admin-main/apps/web-antd/src/` | 直接合并。会将前端页面（`views`）及 API 调用（`api`）文件放入管理后台。 |

> [!IMPORTANT]
> 拷贝完成后：
> 1. 请在 IDE 中**重启后端 API 服务**以加载新接口。
> 2. **刷新浏览器后台页面**，左侧菜单栏就会基于 `demoMenu.sql` 自动渲染出对应的新增模块。

---

## 3. 后端接口开发规范与核心安全

### 3.1. 权限拦截机制 (Sa-Token)
若依系统使用 **Sa-Token** 替代了传统的 Spring Security。对于编写在 Controller 里的每一个需要授权保护的 API，必须加上 `@SaCheckPermission` 注解进行严格控制。
```java
// 必须拥有 "system:demo:query" 权限的账号才能访问该接口
@SaCheckPermission("system:demo:query")
@GetMapping("/list")
public R<List<SysDemo>> list() { ... }
```

### 3.2. 自动记录操作日志 (`@Log`)
在 Controller 方法上使用 `@Log` 注解，系统会异步将该操作的用户信息、参数、IP、执行结果写入后台的 `sys_oper_log`（操作日志）中，方便审计：
```java
@Log(title = "演示模块", businessType = BusinessType.INSERT)
@PostMapping("/add")
public R<Void> add(@RequestBody SysDemoBo bo) { ... }
```

### 3.3. 统一返回对象 `R<T>` 与 分页封装
所有的 Controller 接口必须返回统一的 JSON 格式结构：
*   **普通接口**：返回 `R<T>` 实例（如成功返回 `R.ok(data)`，失败返回 `R.fail(message)`）。
*   **分页表格接口**：返回 `TableDataInfo<T>`（使用内置的 `demoService.selectPageList(bo, pageQuery)` 包装）。

### 3.4. 开放免登录接口 (API 白名单)
如果您需要向第三方平台开放某个外部回调接口（例如 AI 厂商的 Webhook 等），需要**跳过登录验证阻拦**：
1. 打开 `xinba-admin` 模块下的主配置文件：[application.yml](file:///Users/dongze/Downloads/ai-root/xinba-ai-main/xinba-admin/src/main/resources/application.yml)
2. 定位到 `security.ignore-urls` 白名单列表。
3. 追加您的外部接口路径：
   ```yaml
   security:
     ignore-urls:
       - /system/demo/public/**  # 该前缀下的所有接口均允许被外部匿名调用
   ```

---

## 4. 辅助微服务启动与内嵌配置

项目随带了两个十分实用的微服务监控与定时任务调度管理中心，默认保存在 `xinba-extend` 模块中。

### 4.1. 监控与任务中心说明

| 服务名称 | 项目路径 | 默认端口 | 默认登录账号 |
| :--- | :--- | :--- | :--- |
| **Spring Boot Admin 服务监控** | [xinba-monitor-admin](file:///Users/dongze/Downloads/ai-root/xinba-ai-main/xinba-extend/xinba-monitor-admin) | `9090` | **`xinba`** / **`123456`** |
| **SnailJob 定时任务调度中心** | [xinba-snailjob-server](file:///Users/dongze/Downloads/ai-root/xinba-ai-main/xinba-extend/xinba-snailjob-server) | `8800` | **`admin`** / **`123456`** |

> [!TIP]
> **SnailJob 运行前置条件**：请确保已在 MySQL 数据库运行 `xinba-ai-v3_mysql8.sql` 初始好 `sj_` 前缀的数据库表，并且 `xinba-snailjob-server` 模块下的 `application-dev.yml` 配置了正确的 `xinba-ai` 数据库名称。

### 4.2. 动态内联 Iframe 菜单配置规则
如果希望在管理后台直接以内联 Iframe 形式无缝查看上述两套控制台，无需改动前端代码，可在系统后台的 **系统管理 ➡️ 菜单管理** 中直接为它们配置动态 Iframe 链接：

*   **是否外链**：选择 **`否`** （必须选否）。
*   **组件路径**：**清空此栏，保持完全空白** （后端会自动将其解析返回为 `InnerLink` 组件）。
*   **路由地址**：填写您监控服务的实际外网/局域网部署全地址，如：`http://您的服务器IP:9090/admin`。
*   **是否缓存**：选择 **`否`**。
