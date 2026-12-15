-- ============================================================
-- 声音复刻切换到火山 V3 接口（voice_clone + get_voice）
-- 说明：V3 与 V1 mega_tts 不同，使用 X-Api-Key 鉴权（与 TTS 一致），无需 license。
--       本脚本仅更新 sys_config 中的复刻地址配置值，可重复执行（幂等）。
-- 适用范围：已执行过 update-voice-20260728.sql 的环境，或不想重跑整份大脚本时。
-- ============================================================

UPDATE sys_config
SET config_value = 'https://openspeech.bytedance.com/api/v3/tts/voice_clone',
    remark       = 'V3 声音复刻(一键训练)提交地址，X-Api-Key 鉴权',
    update_time  = NOW()
WHERE config_key = 'voice.volcengine.cloneUrl';

UPDATE sys_config
SET config_value = 'https://openspeech.bytedance.com/api/v3/tts/get_voice',
    remark       = 'V3 声音复刻训练状态查询地址 get_voice，X-Api-Key 鉴权',
    update_time  = NOW()
WHERE config_key = 'voice.volcengine.statusUrl';

-- appId / accessToken 在 V3 接口已不再使用（改由 voice.volcengine.apiKey 鉴权），
-- 此处仅更新备注避免歧义，配置值保持空即可。
UPDATE sys_config
SET remark = 'V3 复刻接口已弃用，改为 voice.volcengine.apiKey（X-Api-Key 鉴权），此配置保留不删',
    update_time = NOW()
WHERE config_key = 'voice.volcengine.appId';

UPDATE sys_config
SET remark = 'V3 复刻接口已弃用，改为 voice.volcengine.apiKey（X-Api-Key 鉴权），此配置保留不删',
    update_time = NOW()
WHERE config_key = 'voice.volcengine.accessToken';
