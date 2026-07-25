-- ============================================================
-- 首页热门作品配置 chat_hot_work
-- 用于小程序首页「热门作品」横向卡片：用户点击后用 prompt+ratio 去生图
-- 字段：标题 / 卡片底色 / 封面图 / 生成提示词 / 生图比例 / 跳转链接 / 排序 / 启用状态
-- 模型绑定无需外键，prompt+ratio 直接驱动 pages/gen 生图页
-- 所在目录：docs/script/sql/update/update-hot-work.sql
-- ============================================================

CREATE TABLE `chat_hot_work`  (
                                    `id` bigint NOT NULL COMMENT '主键',
                                    `title` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '标题（卡片标题，如 插画/海报/头像/壁纸）',
                                    `color` varchar(20) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '卡片底色（HEX，如 #22D386）',
                                    `cover` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '封面图 URL（展示用，可空）',
                                    `prompt` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '生成提示词（点击卡片后用此 prompt 生图）',
                                    `ratio` varchar(10) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '生图比例（3:4/1:1/9:16/16:9）',
                                    `url` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '跳转链接（可选，配置后点击直接跳转）',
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
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '首页热门作品配置' ROW_FORMAT = DYNAMIC;

-- ============================================================
-- 初始化 4 条数据（对齐小程序 workMap 现有 mock：插画/海报/头像/壁纸）
-- ============================================================
INSERT INTO `chat_hot_work` (`id`, `title`, `color`, `cover`, `prompt`, `ratio`, `url`, `sort`, `status`, `create_by`, `create_time`, `remark`) VALUES
(1, '插画', '#22D386', NULL, '梦幻森林插画，治愈绿色调', '3:4', NULL, 1, 'Y', 1, NOW(), '首页热门作品-插画'),
(2, '海报', '#FF9F43', NULL, '夏日沙滩复古海报，暖橙阳光', '16:9', NULL, 2, 'Y', 1, NOW(), '首页热门作品-海报'),
(3, '头像', '#2F86FF', NULL, '极简线条情侣头像，清爽蓝色', '1:1', NULL, 3, 'Y', 1, NOW(), '首页热门作品-头像'),
(4, '壁纸', '#41E09A', NULL, '治愈系星空宇航员壁纸，夜空绿', '9:16', NULL, 4, 'Y', 1, NOW(), '首页热门作品-壁纸');

-- ============================================================
-- 后台菜单：AI 管理 → 热门作品
-- 父菜单 id=10000（AI管理 目录）
-- 新增菜单 id=10017（菜单） + 10018-10021（4 个按钮权限）
-- 前端路由靠 sys_menu.component 动态注册（pageMap 自动映射 views/system/hot-work/index.vue）
-- ============================================================

-- 菜单（type=C，component 用于前端自动加载 views/system/hot-work/index.vue）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (10017, '热门作品', 10000, 3, 'hotWork', 'system/hot-work/index', 1, 0, 'C', '0', '0', 'system:hotWork:list', 'ant-design:fire-outlined', 1, NOW(), '小程序首页热门作品配置');

-- 按钮权限（type=F）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES
(10018, '热门作品查询', 10017, 1, '', '', 1, 0, 'F', '0', '0', 'system:hotWork:query', '#', 1, NOW(), ''),
(10019, '热门作品新增', 10017, 2, '', '', 1, 0, 'F', '0', '0', 'system:hotWork:add', '#', 1, NOW(), ''),
(10020, '热门作品修改', 10017, 3, '', '', 1, 0, 'F', '0', '0', 'system:hotWork:edit', '#', 1, NOW(), ''),
(10021, '热门作品删除', 10017, 4, '', '', 1, 0, 'F', '0', '0', 'system:hotWork:remove', '#', 1, NOW(), '');
