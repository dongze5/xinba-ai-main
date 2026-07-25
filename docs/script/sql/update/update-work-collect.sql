-- ============================================================
-- 作品收藏 chat_work_collect
-- 小程序「灵感收藏」页数据支撑：用户登录后收藏热门作品（work_type=hot）
-- 生成图（work_type=image）当前前端为 mock、后端未落库，接口已按 work_type 预留，待生成图真实化后自动支持
-- 所在目录：docs/script/sql/update/update-work-collect.sql
-- ============================================================

CREATE TABLE `chat_work_collect`  (
    `id` bigint NOT NULL COMMENT '主键',
    `user_id` bigint NULL DEFAULT NULL COMMENT '用户ID（来自登录 token：LoginHelper.getUserId()）',
    `work_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '作品ID（热门作品=chat_hot_work.id；生成图预留）',
    `work_type` varchar(16) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '作品类型（hot=热门作品 image=生成图，预留）',
    `create_dept` bigint NULL DEFAULT NULL COMMENT '创建部门',
    `create_by` bigint NULL DEFAULT NULL COMMENT '创建者',
    `create_time` datetime NULL DEFAULT NULL COMMENT '创建时间',
    `update_by` bigint NULL DEFAULT NULL COMMENT '更新者',
    `update_time` datetime NULL DEFAULT NULL COMMENT '更新时间',
    `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NULL DEFAULT NULL COMMENT '备注',
    `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户Id',
    `del_flag` varchar(1) CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci NOT NULL DEFAULT '0' COMMENT '删除标志（0 代表存在 2 代表删除）',
    PRIMARY KEY (`id`) USING BTREE,
    UNIQUE KEY `uk_user_work` (`user_id`, `work_id`, `work_type`, `tenant_id`)
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '作品收藏' ROW_FORMAT = DYNAMIC;
