-- 为平台音色配置表 voice_platform_voice 大幅扩容字段以对接火山引擎完整音色数据
USE `xinba-ai`;
ALTER TABLE `voice_platform_voice` 
ADD COLUMN `avatar` VARCHAR(500) NULL DEFAULT NULL COMMENT '音色头像' AFTER `name`,
ADD COLUMN `gender` VARCHAR(10) NULL DEFAULT NULL COMMENT '性别' AFTER `avatar`,
ADD COLUMN `age` VARCHAR(10) NULL DEFAULT NULL COMMENT '年龄阶段' AFTER `gender`,
ADD COLUMN `emoji` VARCHAR(20) NULL DEFAULT NULL COMMENT '代表Emoji' AFTER `age`,
ADD COLUMN `language_flag` VARCHAR(50) NULL DEFAULT NULL COMMENT '语种国旗' AFTER `emoji`,
ADD COLUMN `category` VARCHAR(50) NULL DEFAULT NULL COMMENT '所属分类' AFTER `language_flag`,
ADD COLUMN `demo_audio` VARCHAR(500) NULL DEFAULT NULL COMMENT '试听音频链接' AFTER `category`;

-- 增加火山引擎开放平台 API 签名 AK / SK 参数配置
INSERT INTO sys_config (config_id, config_name, config_key, config_value, config_type, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (2075200000000000011, '火山引擎-AccessKey', 'voice.volcengine.accessKey', '', 'N', 103, 1, NOW(), 1, NOW(), '火山大模型/智能语音 OpenAPI 签名所用 AccessKey ID，留空则无法自动同步音色');

INSERT INTO sys_config (config_id, config_name, config_key, config_value, config_type, create_dept, create_by, create_time, update_by, update_time, remark)
VALUES (2075200000000000012, '火山引擎-SecretKey', 'voice.volcengine.secretKey', '', 'N', 103, 1, NOW(), 1, NOW(), '火山大模型/智能语音 OpenAPI 签名所用 AccessKey Secret，留空则无法自动同步音色');
