-- ============================================================
-- 新增：声音复刻固定音色代号（speaker_id）配置项
-- 说明：V3 复刻训练/合成不再使用后付费 custom_speaker_id（每次新建槽位会扣 138 元/音色），
--       改为使用控制台预创建的复刻音色（S_ 开头，预付费/免费额度），
--       speaker_id 直接传该固定值即可，无需 custom_speaker_id 字段。
--       本脚本幂等：仅当配置项不存在时插入，可重复执行。
-- 代码侧已用 readConfig("voice.volcengine.cloneSpeakerId", "S_1EJE2sq02") 兜底，
--       本配置项用于在后台「参数设置」可视化修改（如改用 S_TtaE2sq02）。
-- ============================================================

INSERT INTO sys_config (config_id, config_name, config_key, config_value, config_type, create_dept, create_by, create_time, update_by, update_time, remark)
SELECT 2075200000000000013, '声音复刻固定音色ID', 'voice.volcengine.cloneSpeakerId', 'S_1EJE2sq02', 'N', 103, 1, NOW(), 1, NOW(), 'V3 复刻训练/合成使用的固定 speaker_id，对应控制台预创建的复刻音色（预付费/免费额度）；勿填后付费自定义代号，否则会开 138 元/音色槽位费'
FROM DUAL
WHERE NOT EXISTS (SELECT 1 FROM sys_config WHERE config_key = 'voice.volcengine.cloneSpeakerId')
  AND NOT EXISTS (SELECT 1 FROM sys_config WHERE config_id = 2075200000000000013);
