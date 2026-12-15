-- 声音合成历史表补充「语速 speech_rate」字段，用于复用历史时还原语速
-- 幂等：已存在则跳过（Navicat 遇到报错会中断后续语句，故用 information_schema 判断）
SET @db = DATABASE();
SET @col = (SELECT COUNT(*) FROM information_schema.columns WHERE table_schema = @db AND table_name = 'voice_synth_history' AND column_name = 'speech_rate');
SET @sql = IF(@col = 0,
    'ALTER TABLE voice_synth_history ADD COLUMN speech_rate int NULL COMMENT ''语速speech_rate：[-50,100]，100=2.0倍速，-50=0.5倍速，缺省0（1.0倍速）''',
    'SELECT 1');
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
