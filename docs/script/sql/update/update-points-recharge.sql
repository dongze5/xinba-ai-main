-- ----------------------------
-- 积分充值按钮权限（管理员手动为用户充值积分）
-- 日期: 2026-07-21
-- 说明: 充值入口在「用户管理」列表的"更多"菜单中，权限码归入「积分管理」目录统一分配
-- ----------------------------

-- 按钮权限：积分充值（挂在 积分管理 目录 10000 下）
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query_param`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_dept`, `create_by`, `create_time`, `remark`) VALUES
(10006, '积分充值', 10000, 2, '#', '', '', 1, 0, 'F', '0', '0', 'system:points:recharge', '#', 103, 1, NOW(), '管理员手动充值积分');
