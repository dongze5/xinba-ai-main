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
