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
