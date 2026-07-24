-- ----------------------------
-- 积分充值（微信虚拟支付）相关表结构
-- 日期: 2026-07-21
-- ----------------------------

-- 1. sys_user 增加积分余额字段
ALTER TABLE `sys_user`
    ADD COLUMN `points` bigint NULL DEFAULT 0 COMMENT '积分余额' AFTER `user_balance`;

-- ----------------------------
-- 2. 积分充值订单表
-- ----------------------------
DROP TABLE IF EXISTS `sys_points_order`;
CREATE TABLE `sys_points_order` (
    `order_id`       bigint       NOT NULL COMMENT '订单ID',
    `tenant_id`      varchar(20)  NULL DEFAULT '000000' COMMENT '租户编号',
    `out_trade_no`   varchar(64)  NOT NULL COMMENT '商户订单号',
    `user_id`        bigint       NOT NULL COMMENT '用户ID',
    `product_id`     varchar(64)  NOT NULL COMMENT '道具ID',
    `points`         int          NOT NULL COMMENT '充值积分数',
    `amount`         int          NOT NULL COMMENT '金额(单位:分)',
    `status`         varchar(20)  NOT NULL DEFAULT 'PENDING' COMMENT '订单状态(PENDING待支付 SUCCESS成功 FAILED失败)',
    `transaction_id` varchar(64)  NULL DEFAULT NULL COMMENT '微信支付单号',
    `attach`         varchar(255) NULL DEFAULT NULL COMMENT '附加数据',
    `pay_time`       datetime     NULL DEFAULT NULL COMMENT '支付成功时间',
    `create_dept`    bigint       NULL DEFAULT NULL COMMENT '创建部门',
    `create_by`      bigint       NULL DEFAULT NULL COMMENT '创建者',
    `create_time`    datetime     NULL DEFAULT NULL COMMENT '创建时间',
    `update_by`      bigint       NULL DEFAULT NULL COMMENT '更新者',
    `update_time`    datetime     NULL DEFAULT NULL COMMENT '更新时间',
    `remark`         varchar(255) NULL DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`order_id`) USING BTREE,
    UNIQUE INDEX `uk_out_trade_no` (`out_trade_no` ASC) USING BTREE,
    INDEX `idx_user_id` (`user_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '积分充值订单表' ROW_FORMAT = DYNAMIC;

-- ----------------------------
-- 3. 积分流水表
-- ----------------------------
DROP TABLE IF EXISTS `sys_points_ledger`;
CREATE TABLE `sys_points_ledger` (
    `ledger_id`    bigint       NOT NULL COMMENT '流水ID',
    `tenant_id`    varchar(20)  NULL DEFAULT '000000' COMMENT '租户编号',
    `user_id`      bigint       NOT NULL COMMENT '用户ID',
    `type`         varchar(20)  NOT NULL COMMENT '类型(recharge充值 consume消费)',
    `points`       int          NOT NULL COMMENT '变动积分(正数为增加,负数为扣减)',
    `balance`      bigint       NULL DEFAULT NULL COMMENT '变动后余额',
    `title`        varchar(100) NULL DEFAULT NULL COMMENT '标题',
    `ref_order_no` varchar(64)  NULL DEFAULT NULL COMMENT '关联订单号',
    `create_dept`  bigint       NULL DEFAULT NULL COMMENT '创建部门',
    `create_by`    bigint       NULL DEFAULT NULL COMMENT '创建者',
    `create_time`  datetime     NULL DEFAULT NULL COMMENT '创建时间',
    `update_by`    bigint       NULL DEFAULT NULL COMMENT '更新者',
    `update_time`  datetime     NULL DEFAULT NULL COMMENT '更新时间',
    `remark`       varchar(255) NULL DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`ledger_id`) USING BTREE,
    INDEX `idx_user_id` (`user_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '积分流水表' ROW_FORMAT = DYNAMIC;

-- ============================================================
-- 合并自: update-points-package.sql
-- 日期: 2026-07-21
-- 说明: 积分套餐表 + 初始 4 条数据 + 积分管理目录(10000)/套餐菜单(10001)/按钮权限(10002-10005)
-- ============================================================

-- ----------------------------
-- 积分套餐管理（管理后台可配置充值套餐）
-- 日期: 2026-07-21
-- ----------------------------

-- 1. 积分套餐表
DROP TABLE IF EXISTS `sys_points_package`;
CREATE TABLE `sys_points_package` (
    `package_id`   bigint       NOT NULL COMMENT '套餐ID',
    `tenant_id`    varchar(20)  NULL DEFAULT '000000' COMMENT '租户编号',
    `product_id`   varchar(64)  NOT NULL COMMENT '道具ID(需与微信虚拟支付后台道具一致)',
    `package_name` varchar(100) NOT NULL COMMENT '套餐名称',
    `points`       int          NOT NULL COMMENT '积分数',
    `price`        int          NOT NULL COMMENT '价格(单位:分)',
    `sort`         int          NULL DEFAULT 0 COMMENT '显示排序',
    `status`       char(1)      NULL DEFAULT '0' COMMENT '状态(0正常 1停用)',
    `create_dept`  bigint       NULL DEFAULT NULL COMMENT '创建部门',
    `create_by`    bigint       NULL DEFAULT NULL COMMENT '创建者',
    `create_time`  datetime     NULL DEFAULT NULL COMMENT '创建时间',
    `update_by`    bigint       NULL DEFAULT NULL COMMENT '更新者',
    `update_time`  datetime     NULL DEFAULT NULL COMMENT '更新时间',
    `remark`       varchar(255) NULL DEFAULT NULL COMMENT '备注',
    PRIMARY KEY (`package_id`) USING BTREE,
    UNIQUE INDEX `uk_product_id` (`product_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '积分套餐表' ROW_FORMAT = DYNAMIC;

-- 2. 初始套餐数据（与微信虚拟支付后台道具一一对应，价格为分）
INSERT INTO `sys_points_package` (`package_id`, `tenant_id`, `product_id`, `package_name`, `points`, `price`, `sort`, `status`, `create_dept`, `create_by`, `create_time`) VALUES
(1001, '000000', 'points_100',  '100积分',  100,  600,  1, '0', 103, 1, NOW()),
(1002, '000000', 'points_300',  '300积分',  300,  1800, 2, '0', 103, 1, NOW()),
(1003, '000000', 'points_500',  '500积分',  500,  2800, 3, '0', 103, 1, NOW()),
(1004, '000000', 'points_1000', '1000积分', 1000, 5200, 4, '0', 103, 1, NOW());

-- 3. 菜单与按钮权限
-- 3.1 顶层目录：积分管理
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query_param`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_dept`, `create_by`, `create_time`, `remark`) VALUES
(10000, '积分管理', 0, 5, 'points', '', '', 1, 0, 'M', '0', '0', '', 'ant-design:money-collect-outlined', 103, 1, NOW(), '积分管理目录');

-- 3.2 菜单：积分套餐
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query_param`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_dept`, `create_by`, `create_time`, `remark`) VALUES
(10001, '积分套餐', 10000, 1, 'package', 'system/points-package/index', '', 1, 0, 'C', '0', '0', 'system:pointsPackage:list', 'ant-design:appstore-outlined', 103, 1, NOW(), '积分套餐菜单');

-- 3.3 按钮权限
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query_param`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_dept`, `create_by`, `create_time`, `remark`) VALUES
(10002, '套餐查询', 10001, 1, '#', '', '', 1, 0, 'F', '0', '0', 'system:pointsPackage:query',  '#', 103, 1, NOW(), ''),
(10003, '套餐新增', 10001, 2, '#', '', '', 1, 0, 'F', '0', '0', 'system:pointsPackage:add',    '#', 103, 1, NOW(), ''),
(10004, '套餐修改', 10001, 3, '#', '', '', 1, 0, 'F', '0', '0', 'system:pointsPackage:edit',   '#', 103, 1, NOW(), ''),
(10005, '套餐删除', 10001, 4, '#', '', '', 1, 0, 'F', '0', '0', 'system:pointsPackage:remove', '#', 103, 1, NOW(), '');

-- ============================================================
-- 合并自: update-points-recharge.sql
-- 日期: 2026-07-21
-- 说明: 积分充值按钮权限 menu_id=10006
-- ============================================================

-- ----------------------------
-- 积分充值按钮权限（管理员手动为用户充值积分）
-- 日期: 2026-07-21
-- 说明: 充值入口在「用户管理」列表的"更多"菜单中，权限码归入「积分管理」目录统一分配
-- ----------------------------

-- 按钮权限：积分充值（挂在 积分管理 目录 10000 下）
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query_param`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_dept`, `create_by`, `create_time`, `remark`) VALUES
(10006, '积分充值', 10000, 2, '#', '', '', 1, 0, 'F', '0', '0', 'system:points:recharge', '#', 103, 1, NOW(), '管理员手动充值积分');

-- ============================================================
-- 合并自: update-ai-billing-config.sql
-- 日期: 2026-07-23
-- 说明: AI 计费配置 sys_config（AI对话 tokens/积分、AI生图 积分/张）
-- ============================================================

-- AI 计费配置（管理后台 → 系统管理 → 配置管理 可修改）
-- ai.chat.tokens.per.point: 1 积分 = ? Tokens（默认 200）
-- ai.image.points.per.image: AI 生图 ? 积分/张（默认 50）
INSERT INTO sys_config (config_id, config_name, config_key, config_value, config_type, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (2075200000000000001, 'AI对话-每积分对应Tokens数', 'ai.chat.tokens.per.point', '200', 'N', 103, 1, NOW(), 1, NOW(), '1 积分 = N Tokens，AI 对话按此比例扣除积分');

INSERT INTO sys_config (config_id, config_name, config_key, config_value, config_type, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (2075200000000000002, 'AI生图-每张消耗积分', 'ai.image.points.per.image', '50', 'N', 103, 1, NOW(), 1, NOW(), 'AI 生图每张扣除 N 积分');

-- ============================================================
-- 合并自: update-ledger-detail-fields.sql
-- 日期: 2026-07-23
-- 说明: sys_points_ledger 增加消费明细字段（consume_type/tokens/model_name/conversation_id）
-- ============================================================

-- sys_points_ledger 增加消费明细字段
ALTER TABLE sys_points_ledger ADD COLUMN consume_type varchar(20) DEFAULT NULL COMMENT '消费类型: chat=AI对话, image=AI生图' AFTER ref_order_no;
ALTER TABLE sys_points_ledger ADD COLUMN tokens bigint DEFAULT NULL COMMENT '消耗Tokens数(AI对话)' AFTER consume_type;
ALTER TABLE sys_points_ledger ADD COLUMN model_name varchar(64) DEFAULT NULL COMMENT '使用的模型名称' AFTER tokens;
ALTER TABLE sys_points_ledger ADD COLUMN conversation_id varchar(64) DEFAULT NULL COMMENT '会话ID(AI对话关联)' AFTER model_name;

-- ============================================================
-- 合并自: update-points-to-ai-menu.sql
-- 日期: 2026-07-23
-- 说明: 积分管理目录改名"AI管理" + 新增 AI计费参数菜单(10007) + 按钮权限(10008-10011)
-- ============================================================

-- ----------------------------
-- 把"积分管理"目录改名为"AI管理"，并在其下新增"AI 计费参数"子菜单
-- 日期: 2026-07-23
-- 说明:
--   1. 菜单 10000 名称/路径/图标更新（保留 menu_id 以让原"积分套餐"子菜单 10001 仍能挂在新目录下）
--   2. 积分套餐(10001-10005) 与 积分充值按钮(10006) 保持不变
--   3. 新增 10007~10011：AI 计费参数子菜单 + 4 个按钮权限
--   4. 原 ai.* 配置数据保持在 sys_config 表，前端新视图默认按 configKey LIKE 'ai.%' 过滤
-- ----------------------------

-- 1. 更新目录：积分管理 → AI管理（保留 id=10000，子菜单关系不破）
UPDATE `sys_menu`
SET `menu_name` = 'AI管理',
    `path`      = 'ai',
    `icon`      = 'ant-design:robot-outlined',
    `remark`    = 'AI管理目录'
WHERE `menu_id` = 10000;

-- 2. 新增子菜单：AI 计费参数
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query_param`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_dept`, `create_by`, `create_time`, `remark`) VALUES
(10007, 'AI计费参数', 10000, 2, 'ai-config', 'system/ai-config/index', '', 1, 0, 'C', '0', '0', 'system:aiConfig:list', 'ant-design:setting-outlined', 103, 1, NOW(), 'AI计费参数菜单');

-- 3. 按钮权限（4 个，对齐积分套餐的权限码风格）
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query_param`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_dept`, `create_by`, `create_time`, `remark`) VALUES
(10008, '参数查询', 10007, 1, '#', '', '', 1, 0, 'F', '0', '0', 'system:aiConfig:query',  '#', 103, 1, NOW(), ''),
(10009, '参数新增', 10007, 2, '#', '', '', 1, 0, 'F', '0', '0', 'system:aiConfig:add',    '#', 103, 1, NOW(), ''),
(10010, '参数修改', 10007, 3, '#', '', '', 1, 0, 'F', '0', '0', 'system:aiConfig:edit',   '#', 103, 1, NOW(), ''),
(10011, '参数删除', 10007, 4, '#', '', '', 1, 0, 'F', '0', '0', 'system:aiConfig:remove', '#', 103, 1, NOW(), '');

-- ============================================================
-- 合并自: update-quick-entry-menu.sql
-- 日期: 2026-07-24
-- 说明: AI管理目录下新增"首页快捷入口"菜单(10012) + 4 个按钮权限(10013-10016)
-- ============================================================

-- ============================================================
-- 后台菜单：AI 管理 → 首页快捷入口
-- 父菜单 id=10000（上一轮 update-points-to-ai-menu.sql 已改为 AI 管理）
-- 新增菜单 id=10012（菜单） + 10013-10016（4 个按钮权限）
-- ============================================================

-- 菜单（type=C 目录/菜单，path + component 用于前端自动加载 views/system/quick-entry/index.vue）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (10012, '首页快捷入口', 10000, 2, 'quickEntry', 'system/quick-entry/index', 1, 0, 'C', '0', '0', 'system:quickEntry:list', 'ant-design:appstore-outlined', 1, NOW(), '小程序首页快捷入口配置');

-- 按钮权限（type=F）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES
(10013, '首页快捷入口查询', 10012, 1, '', '', 1, 0, 'F', '0', '0', 'system:quickEntry:query', '#', 1, NOW(), ''),
(10014, '首页快捷入口新增', 10012, 2, '', '', 1, 0, 'F', '0', '0', 'system:quickEntry:add', '#', 1, NOW(), ''),
(10015, '首页快捷入口修改', 10012, 3, '', '', 1, 0, 'F', '0', '0', 'system:quickEntry:edit', '#', 1, NOW(), ''),
(10016, '首页快捷入口删除', 10012, 4, '', '', 1, 0, 'F', '0', '0', 'system:quickEntry:remove', '#', 1, NOW(), '');

-- ============================================================
-- 合并自: update-chat-quick-entry.sql
-- 日期: 2026-07-24
-- 说明: 首页快捷入口表 chat_quick_entry + 4 条种子数据
-- ============================================================

-- ============================================================
-- 首页快捷入口配置 chat_quick_entry
-- 用于小程序首页 4 个卡片（智能聊天/策划脑暴/智能翻译/周易八卦...）
-- 字段：名称 / 图标 / 颜色 / 描述 / 绑定模型 / 系统提示词 / 推荐chips / 排序 / 启用状态
-- 模型绑定使用 model_name 字符串（关联 chat_model.model_name），不外键约束
-- ============================================================

CREATE TABLE `chat_quick_entry`  (
                                    `id` bigint NOT NULL COMMENT '主键',
                                    `name` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '名称（卡片标题）',
                                    `icon` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '图标 class（如 i-carbon-chat，对应 UnoCSS）',
                                    `color` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '颜色（HEX，如 #22D386）',
                                    `desc` varchar(200) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '描述',
                                    `model_name` varchar(100) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '绑定的模型名称（关联 chat_model.model_name，字符串关联）',
                                    `system_prompt` text CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL COMMENT '系统提示词（点击进入后的打招呼文案）',
                                    `suggest_chips` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '推荐芯片，竖线 | 分隔',
                                    `sort` int NULL DEFAULT 0 COMMENT '排序（升序）',
                                    `status` char(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT 'Y' COMMENT '状态（Y=启用 N=停用，与 sys_dict dict_type=sys_yes_no 一致）',
                                    `create_dept` bigint NULL DEFAULT NULL COMMENT '创建部门',
                                    `create_by` bigint NULL DEFAULT NULL COMMENT '创建者',
                                    `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
                                    `update_by` bigint NULL DEFAULT NULL COMMENT '更新者',
                                    `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
                                    `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '备注',
                                    `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户Id',
                                    PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '首页快捷入口配置' ROW_FORMAT = DYNAMIC;

-- ============================================================
-- 初始化 4 条数据（迁移 xinba-app/src/pages/index/components/HomeContent.vue
-- 与 store/chat.ts 里的硬编码，确保改完即用、平滑切换）
-- ============================================================
INSERT INTO `chat_quick_entry` (`id`, `name`, `icon`, `color`, `desc`, `model_name`, `system_prompt`, `suggest_chips`, `sort`, `status`, `create_by`, `create_time`, `remark`) VALUES
(1, '智能聊天', 'i-carbon-chat', '#22D386', '通用对话助手', NULL, '你好！我是你的智能助手。今天想聊点什么，还是需要帮你生成内容？', '随便聊聊|帮我写文案|生成一张图', 1, 'Y', 1, NOW(), '首页第一个卡片'),
(2, '策划脑暴', 'i-carbon-idea', '#FF6B6B', '品牌起名、营销方案', NULL, '你好！我是你的智能策划脑暴助手。我可以帮你进行品牌起名、撰写营销方案或进行创意脑暴。今天想创意脑暴点什么？', '帮我给咖啡店起名|写一份防晒霜营销方案|新茶饮创意脑暴', 2, 'Y', 1, NOW(), '首页第二个卡片'),
(3, '智能翻译', 'i-carbon-globe', '#2F86FF', '30+语言一键互译', NULL, '需要翻译什么内容呢？支持 30+ 种语言～', '再翻译一段|导出文档|换种语言', 3, 'Y', 1, NOW(), '首页第三个卡片'),
(4, '周易八卦', 'i-carbon-compass', '#E5B26E', '起卦占卜，推演乾坤运势', NULL, '你好！我是你的智能周易八卦推演助手。太极生两仪，两仪生四象，四象生八卦。请问您今日想占卜何事？', '占卜今日运势|帮我测算姻缘|推演事业发展', 4, 'Y', 1, NOW(), '首页第四个卡片');

