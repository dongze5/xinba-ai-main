-- ============================================================
-- 首页轮播图配置 chat_home_banner
-- 用于小程序首页 CTA 卡片（灵感生图）背景轮播：单图时直接展示，多图时横向滑动
-- 字段：图片 / 跳转链接 / 排序 / 启用状态
-- 配 url 时点击跳外链（pages/webview）；否则跳生图页（保留原行为）
-- 所在目录：docs/script/sql/update/update-home-banner.sql
-- ============================================================

CREATE TABLE `chat_home_banner`  (
                                      `id` bigint NOT NULL COMMENT '主键',
                                      `image` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL COMMENT '图片 URL（必填，支持外链或 OSS）',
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
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '首页轮播图配置' ROW_FORMAT = DYNAMIC;

-- ============================================================
-- 后台菜单：AI 管理 → 首页轮播
-- 父菜单 id=10000（AI管理 目录）
-- 新增菜单 id=10022（菜单） + 10023-10026（4 个按钮权限）
-- 前端路由靠 sys_menu.component 动态注册（pageMap 自动映射 views/system/home-banner/index.vue）
-- ============================================================

-- 菜单（type=C，component 用于前端自动加载 views/system/home-banner/index.vue）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES (10022, '首页轮播', 10000, 4, 'homeBanner', 'system/home-banner/index', 1, 0, 'C', '0', '0', 'system:homeBanner:list', 'ant-design:picture-outlined', 1, NOW(), '小程序首页轮播图配置');

-- 按钮权限（type=F）
INSERT INTO sys_menu (menu_id, menu_name, parent_id, order_num, path, component, is_frame, is_cache, menu_type, visible, status, perms, icon, create_by, create_time, remark)
VALUES
(10023, '首页轮播查询', 10022, 1, '', '', 1, 0, 'F', '0', '0', 'system:homeBanner:query', '#', 1, NOW(), ''),
(10024, '首页轮播新增', 10022, 2, '', '', 1, 0, 'F', '0', '0', 'system:homeBanner:add', '#', 1, NOW(), ''),
(10025, '首页轮播修改', 10022, 3, '', '', 1, 0, 'F', '0', '0', 'system:homeBanner:edit', '#', 1, NOW(), ''),
(10026, '首页轮播删除', 10022, 4, '', '', 1, 0, 'F', '0', '0', 'system:homeBanner:remove', '#', 1, NOW(), '');