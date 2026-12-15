-- ----------------------------
-- 声音模块（语音合成 + 声音复刻）数据库脚本
-- 日期: 2026-07-28
-- 说明:
--   1) 三张业务表: voice_platform_voice(平台音色) / voice_clone_task(复刻任务) / voice_synth_history(合成历史)
--   2) 8 项系统配置种子(ai.volcengine.* 与 ai.voice.*)，管理后台「AI管理 → AI计费参数」页可改
--   3) 声音管理菜单(挂在 AI管理 目录 10000 下) + 按钮权限
-- 依赖: 已存在 sys_config / sys_menu / sys_points_ledger(含 consume_type 字段)
-- 注意: 本脚本幂等，可重复执行（开头先清理再插入，不会因主键冲突中断）
-- ----------------------------

-- ============================================================
-- 0. 幂等清理（重复执行时先移除旧数据，避免主键冲突导致后续语句中断）
-- ============================================================
DELETE FROM sys_config WHERE config_id BETWEEN 2075200000000000003 AND 2075200000000000010;
DELETE FROM sys_config WHERE config_key LIKE 'ai.volcengine.%';
DELETE FROM sys_config WHERE config_key LIKE 'voice.volcengine.%';
-- 注意：10020-10029 已被其他脚本占用（热门作品 10020-10021 / 首页轮播 10022-10026），绝不可在此删除！
-- 本脚本只清理自己占用的 10030-10042，重复执行可安全重建声音模块菜单。
DELETE FROM sys_menu   WHERE menu_id IN (10030,10031,10032,10033,10034,10035,10036,10037,10038,10039,
                                          10040,10041,10042);
DELETE FROM sys_role_menu WHERE menu_id IN (10030,10031,10032,10033,10034,10035,10036,10037,10038,10039,
                                            10040,10041,10042);

-- ============================================================
-- 1. 业务表结构
-- ============================================================

-- 1.1 平台音色表（对应火山大模型平台音色 voice_type，由运营在管理后台维护）
DROP TABLE IF EXISTS `voice_platform_voice`;
CREATE TABLE `voice_platform_voice` (
    `id`          bigint       NOT NULL COMMENT '主键(雪花ID)',
    `tenant_id`   varchar(20)  NULL DEFAULT '000000' COMMENT '租户编号',
    `voice_type`  varchar(100) NULL DEFAULT NULL COMMENT '火山 voice_type，如 zh_female_qingxin',
    `name`        varchar(100) NULL DEFAULT NULL COMMENT '展示名称',
    `description` varchar(500) NULL DEFAULT NULL COMMENT '描述',
    `status`      varchar(20)  NULL DEFAULT '1' COMMENT '状态(0停用 1启用)',
    `sort`        bigint       NULL DEFAULT 0 COMMENT '排序(升序)',
    `del_flag`    varchar(1)   NULL DEFAULT '0' COMMENT '删除标志(0存在 1删除)',
    `remark`      varchar(255) NULL DEFAULT NULL COMMENT '备注',
    `version`     bigint       NULL DEFAULT 0 COMMENT '乐观锁版本',
    `create_dept` bigint       NULL DEFAULT NULL COMMENT '创建部门',
    `create_by`   bigint       NULL DEFAULT NULL COMMENT '创建者',
    `create_time` datetime     NULL DEFAULT NULL COMMENT '创建时间',
    `update_by`   bigint       NULL DEFAULT NULL COMMENT '更新者',
    `update_time` datetime     NULL DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (`id`) USING BTREE,
    INDEX `idx_tenant_id` (`tenant_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '平台音色配置表' ROW_FORMAT = DYNAMIC;

-- 1.2 声音复刻任务表
DROP TABLE IF EXISTS `voice_clone_task`;
CREATE TABLE `voice_clone_task` (
    `id`          bigint       NOT NULL COMMENT '主键(雪花ID)',
    `tenant_id`   varchar(20)  NULL DEFAULT '000000' COMMENT '租户编号',
    `user_id`     bigint       NOT NULL COMMENT '所属用户ID',
    `name`        varchar(100) NULL DEFAULT NULL COMMENT '音色名称(用户自定义)',
    `speaker_id`  varchar(100) NULL DEFAULT NULL COMMENT '火山音色ID(S_/xinba 开头，用于TTS的speaker)',
    `status`      varchar(20)  NULL DEFAULT '1' COMMENT '训练状态(0提交 1训练中 2成功 3失败)',
    `demo_audio`  varchar(500) NULL DEFAULT NULL COMMENT '训练成功后试听音频地址',
    `model_type`  int          NULL DEFAULT 4 COMMENT '复刻模型类型(1=ICL1.0 4=ICL2.0)',
    `audio_url`   varchar(500) NULL DEFAULT NULL COMMENT '上传的原始音频OSS地址(留档)',
    `is_default`  varchar(1)   NULL DEFAULT '0' COMMENT '是否用户默认音色(0否 1是)',
    `del_flag`    varchar(1)   NULL DEFAULT '0' COMMENT '删除标志(0存在 1删除)',
    `remark`      varchar(255) NULL DEFAULT NULL COMMENT '备注',
    `version`     bigint       NULL DEFAULT 0 COMMENT '乐观锁版本',
    `create_dept` bigint       NULL DEFAULT NULL COMMENT '创建部门',
    `create_by`   bigint       NULL DEFAULT NULL COMMENT '创建者',
    `create_time` datetime     NULL DEFAULT NULL COMMENT '创建时间',
    `update_by`   bigint       NULL DEFAULT NULL COMMENT '更新者',
    `update_time` datetime     NULL DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (`id`) USING BTREE,
    INDEX `idx_user_id` (`user_id` ASC) USING BTREE,
    INDEX `idx_tenant_id` (`tenant_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '声音复刻任务表' ROW_FORMAT = DYNAMIC;

-- 1.3 语音合成历史表
DROP TABLE IF EXISTS `voice_synth_history`;
CREATE TABLE `voice_synth_history` (
    `id`          bigint       NOT NULL COMMENT '主键(雪花ID)',
    `tenant_id`   varchar(20)  NULL DEFAULT '000000' COMMENT '租户编号',
    `user_id`     bigint       NOT NULL COMMENT '所属用户ID',
    `voice_type`  varchar(20)  NULL DEFAULT NULL COMMENT '音色类别(platform=平台音色 clone=复刻音色)',
    `voice_id`    varchar(100) NULL DEFAULT NULL COMMENT '使用的音色ID(voice_type 或 speaker_id)',
    `voice_name`  varchar(100) NULL DEFAULT NULL COMMENT '音色名称(冗余展示)',
    `text`        text         NULL COMMENT '合成文本',
    `prompt`      varchar(255) NULL DEFAULT NULL COMMENT '语音指令(语气/情感控制，仅平台音色支持，可空)',
    `audio_url`   varchar(500) NULL DEFAULT NULL COMMENT '合成音频OSS地址',
    `duration`    bigint       NULL DEFAULT NULL COMMENT '音频时长(毫秒)',
    `cost_points` int          NULL DEFAULT 0 COMMENT '消耗积分',
    `del_flag`    varchar(1)   NULL DEFAULT '0' COMMENT '删除标志(0存在 1删除)',
    `remark`      varchar(255) NULL DEFAULT NULL COMMENT '备注',
    `version`     bigint       NULL DEFAULT 0 COMMENT '乐观锁版本',
    `create_dept` bigint       NULL DEFAULT NULL COMMENT '创建部门',
    `create_by`   bigint       NULL DEFAULT NULL COMMENT '创建者',
    `create_time` datetime     NULL DEFAULT NULL COMMENT '创建时间',
    `update_by`   bigint       NULL DEFAULT NULL COMMENT '更新者',
    `update_time` datetime     NULL DEFAULT NULL COMMENT '更新时间',
    PRIMARY KEY (`id`) USING BTREE,
    INDEX `idx_user_id` (`user_id` ASC) USING BTREE,
    INDEX `idx_tenant_id` (`tenant_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '语音合成历史表' ROW_FORMAT = DYNAMIC;

-- ============================================================
-- 2. 系统配置种子（AI计费参数页 ai-config 可改）
--    说明: apiKey / appId / accessToken 初始留空，部署后在「AI计费参数」页填入火山控制台对应值
-- ============================================================

INSERT INTO sys_config (config_id, config_name, config_key, config_value, config_type, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (2075200000000000003, '火山引擎-APIKey', 'voice.volcengine.apiKey', '', 'N', 103, 1, NOW(), 1, NOW(), '火山大模型 TTS 调用鉴权 X-Api-Key，留空则无法合成');

INSERT INTO sys_config (config_id, config_name, config_key, config_value, config_type, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (2075200000000000004, '火山引擎-APPID', 'voice.volcengine.appId', '', 'N', 103, 1, NOW(), 1, NOW(), 'V3 复刻接口已弃用，改为 voice.volcengine.apiKey（X-Api-Key 鉴权），此配置保留不删');

INSERT INTO sys_config (config_id, config_name, config_key, config_value, config_type, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (2075200000000000005, '火山引擎-AccessToken', 'voice.volcengine.accessToken', '', 'N', 103, 1, NOW(), 1, NOW(), 'V3 复刻接口已弃用，改为 voice.volcengine.apiKey（X-Api-Key 鉴权），此配置保留不删');

INSERT INTO sys_config (config_id, config_name, config_key, config_value, config_type, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (2075200000000000006, '火山引擎-TTS地址', 'voice.volcengine.ttsUrl', 'https://openspeech.bytedance.com/api/v3/tts/unidirectional', 'N', 103, 1, NOW(), 1, NOW(), 'V3 大模型语音合成 HTTP Chunked 单向流式地址');

INSERT INTO sys_config (config_id, config_name, config_key, config_value, config_type, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (2075200000000000007, '火山引擎-复刻提交地址', 'voice.volcengine.cloneUrl', 'https://openspeech.bytedance.com/api/v3/tts/voice_clone', 'N', 103, 1, NOW(), 1, NOW(), 'V3 声音复刻(一键训练)提交地址，X-Api-Key 鉴权');

INSERT INTO sys_config (config_id, config_name, config_key, config_value, config_type, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (2075200000000000008, '火山引擎-复刻状态地址', 'voice.volcengine.statusUrl', 'https://openspeech.bytedance.com/api/v3/tts/get_voice', 'N', 103, 1, NOW(), 1, NOW(), 'V3 声音复刻训练状态查询地址 get_voice，X-Api-Key 鉴权');

INSERT INTO sys_config (config_id, config_name, config_key, config_value, config_type, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (2075200000000000009, '语音合成-每字积分', 'ai.voice.points.per.char', '1', 'N', 103, 1, NOW(), 1, NOW(), '语音合成积分 = 该值 × 文本字数，最少 1 积分');

INSERT INTO sys_config (config_id, config_name, config_key, config_value, config_type, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (2075200000000000010, '声音复刻-固定积分', 'ai.voice.clone.fixed.points', '100', 'N', 103, 1, NOW(), 1, NOW(), '每次声音复刻训练成功的固定消耗积分(训练完成时扣除)');

-- ============================================================
-- 3. 声音管理菜单（挂在 AI管理 目录 10000 下，使用未被占用的 10030-10039 段）
-- ============================================================

-- 3.1 目录：声音管理
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query_param`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_dept`, `create_by`, `create_time`, `remark`) VALUES
(10030, '声音管理', 10000, 3, 'voice', '', '', 1, 0, 'M', '0', '0', '', 'ant-design:audio-outlined', 103, 1, NOW(), '声音管理目录');

-- 3.2 菜单：平台音色
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query_param`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_dept`, `create_by`, `create_time`, `remark`) VALUES
(10031, '平台音色', 10030, 1, 'platformVoice', 'voice/platformVoice/index', '', 1, 0, 'C', '0', '0', 'voice:platformVoice:list', 'ant-design:sound-outlined', 103, 1, NOW(), '平台音色菜单');

-- 3.3 菜单：复刻任务
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query_param`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_dept`, `create_by`, `create_time`, `remark`) VALUES
(10032, '复刻任务', 10030, 2, 'cloneTask', 'voice/cloneTask/index', '', 1, 0, 'C', '0', '0', 'voice:cloneTask:list', 'ant-design:audio-outlined', 103, 1, NOW(), '声音复刻任务菜单');

-- 3.4 菜单：合成历史
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query_param`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_dept`, `create_by`, `create_time`, `remark`) VALUES
(10033, '合成历史', 10030, 3, 'synthHistory', 'voice/synthHistory/index', '', 1, 0, 'C', '0', '0', 'voice:synthHistory:list', 'ant-design:history-outlined', 103, 1, NOW(), '语音合成历史菜单');

-- 3.5 按钮权限
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query_param`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_dept`, `create_by`, `create_time`, `remark`) VALUES
(10034, '平台音色查询', 10031, 1, '#', '', '', 1, 0, 'F', '0', '0', 'voice:platformVoice:query',  '#', 103, 1, NOW(), ''),
(10035, '平台音色新增', 10031, 2, '#', '', '', 1, 0, 'F', '0', '0', 'voice:platformVoice:add',    '#', 103, 1, NOW(), ''),
(10036, '平台音色修改', 10031, 3, '#', '', '', 1, 0, 'F', '0', '0', 'voice:platformVoice:edit',   '#', 103, 1, NOW(), ''),
(10037, '平台音色删除', 10031, 4, '#', '', '', 1, 0, 'F', '0', '0', 'voice:platformVoice:remove', '#', 103, 1, NOW(), ''),
(10038, '复刻任务删除', 10032, 1, '#', '', '', 1, 0, 'F', '0', '0', 'voice:cloneTask:remove', '#', 103, 1, NOW(), ''),
(10039, '合成历史删除', 10033, 1, '#', '', '', 1, 0, 'F', '0', '0', 'voice:synthHistory:remove', '#', 103, 1, NOW(), '');

-- 3.6 菜单：声音参数配置（管火山引擎供应商配置，config_key 前缀 voice.volcengine.）
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query_param`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_dept`, `create_by`, `create_time`, `remark`) VALUES
(10040, '声音参数配置', 10030, 4, 'voiceConfig', 'voice/voiceConfig/index', '', 1, 0, 'C', '0', '0', 'voice:voiceConfig:list', 'ant-design:control-outlined', 103, 1, NOW(), '声音参数配置(火山引擎密钥与接口地址)');

-- 3.7 按钮权限：仅编辑（种子数据不允许新增/删除）
INSERT INTO `sys_menu` (`menu_id`, `menu_name`, `parent_id`, `order_num`, `path`, `component`, `query_param`, `is_frame`, `is_cache`, `menu_type`, `visible`, `status`, `perms`, `icon`, `create_dept`, `create_by`, `create_time`, `remark`) VALUES
(10041, '声音参数查询', 10040, 1, '#', '', '', 1, 0, 'F', '0', '0', 'voice:voiceConfig:query', '#', 103, 1, NOW(), ''),
(10042, '声音参数修改', 10040, 2, '#', '', '', 1, 0, 'F', '0', '0', 'voice:voiceConfig:edit',  '#', 103, 1, NOW(), '');

-- ============================================================
-- 4. 角色授权（给所有角色授予声音管理菜单/按钮权限，超管也会写入以求保险）
-- ============================================================
INSERT INTO sys_role_menu (role_id, menu_id)
SELECT r.role_id, m.menu_id
FROM sys_role r
CROSS JOIN sys_menu m
WHERE m.menu_id BETWEEN 10030 AND 10042
  AND NOT EXISTS (
    SELECT 1 FROM sys_role_menu rm
    WHERE rm.role_id = r.role_id AND rm.menu_id = m.menu_id
  );

-- ============================================================
-- 5. 验证（执行后取消注释查看，或直接另开查询核对）
-- ============================================================
-- SELECT menu_id, parent_id, menu_name, order_num FROM sys_menu WHERE menu_id BETWEEN 10030 AND 10042 ORDER BY menu_id;
-- SELECT config_key FROM sys_config WHERE config_key LIKE 'ai.voice.%' OR config_key LIKE 'voice.volcengine.%';
