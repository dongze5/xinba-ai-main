-- ============================================================
-- 语音合成历史表补充 prompt（语音指令）列
-- 日期: 2026-08-03
-- 说明: 历史记录需保存语音指令，点击「复用」时才能把指令回填到合成页
--       （之前该字段缺失，导致复用后语音指令不回填）
-- 幂等: 已存在 prompt 列时跳过，可重复执行
-- 依赖: voice_synth_history 表已存在（update-voice-20260728.sql 已建）
-- ============================================================

SET @col_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'voice_synth_history'
      AND COLUMN_NAME = 'prompt'
);

SET @ddl = IF(
    @col_exists = 0,
    'ALTER TABLE `voice_synth_history` ADD COLUMN `prompt` varchar(255) NULL DEFAULT NULL COMMENT ''语音指令(语气/情感控制，仅平台音色支持，可空)'' AFTER `text`',
    'SELECT ''prompt column already exists, skip'''
);

PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 验证：应能看到 prompt 列
-- SELECT COLUMN_NAME, COLUMN_TYPE, COLUMN_COMMENT
-- FROM information_schema.COLUMNS
-- WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'voice_synth_history'
--   AND COLUMN_NAME = 'prompt';
