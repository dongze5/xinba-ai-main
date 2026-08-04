package com.xinba.service.voice.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xinba.common.core.exception.ServiceException;
import com.xinba.common.oss.entity.UploadResult;
import com.xinba.common.oss.factory.OssFactory;
import com.xinba.common.tenant.helper.TenantHelper;
import com.xinba.config.VolcengineVoiceClient;
import com.xinba.domain.entity.voice.VoiceCloneTask;
import com.xinba.domain.vo.voice.VoiceCloneTaskVo;
import com.xinba.mapper.voice.VoiceCloneTaskMapper;
import com.xinba.service.voice.IVoiceCloneService;
import com.xinba.system.service.ISysConfigService;
import com.xinba.system.service.ISysPointsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;

/**
 * 声音复刻服务实现
 *
 * @author xinba
 * @date 2026-07-28
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class VoiceCloneServiceImpl implements IVoiceCloneService {

    private final VoiceCloneTaskMapper cloneTaskMapper;
    private final ISysConfigService configService;
    private final ISysPointsService pointsService;
    private final VolcengineVoiceClient voiceClient;

    private static final String DEFAULT_CLONE_URL = "https://openspeech.bytedance.com/api/v3/tts/voice_clone";
    private static final String DEFAULT_STATUS_URL = "https://openspeech.bytedance.com/api/v3/tts/get_voice";

    @Override
    public Long submitClone(Long userId, String name, byte[] audioBytes, String audioFormat) {
        // 固定使用控制台预创建的复刻音色（speaker_id，预付费/免费额度，不走后付费 custom_speaker_id 以免槽位费）
        String speakerId = readConfig("voice.volcengine.cloneSpeakerId", "S_1EJE2sq02");

        VoiceCloneTask task = new VoiceCloneTask();
        task.setUserId(userId);
        task.setName(name);
        task.setSpeakerId(speakerId);
        task.setStatus("1"); // 训练中
        task.setModelType(5); // V3 复刻 2.0
        try {
            UploadResult uploadResult = OssFactory.instance().uploadSuffix(audioBytes, audioFormat, "audio/" + audioFormat);
            task.setAudioUrl(uploadResult.getUrl());
        } catch (Exception e) {
            log.warn("原始音频归档OSS失败(忽略)", e);
        }

        // V3 鉴权使用 X-Api-Key（与 TTS 同源），无需 appId/accessToken/license
        String apiKey = readConfig("voice.volcengine.apiKey");
        String cloneUrl = readConfig("voice.volcengine.cloneUrl", DEFAULT_CLONE_URL);
        try {
            VolcengineVoiceClient.VoiceCloneResult res = voiceClient.voiceClone(
                cloneUrl, apiKey, speakerId, audioBytes, audioFormat, null, 0);

            // 火山提交成功后才入库，避免 API 失败产生 status=1 的脏数据
            int huoStatus = res.getStatus();
            if (huoStatus == 2 || huoStatus == 4) {
                // 极少情况提交即完成，直接标记成功
                task.setStatus("2");
                task.setDemoAudio(res.getDemoAudio());
                if (res.getModelType() != 0) {
                    task.setModelType(res.getModelType());
                }
                cloneTaskMapper.insert(task);
                boolean ok = pointsService.deductVoiceClonePoints(userId, speakerId);
                if (!ok) {
                    log.warn("用户 {} 复刻积分不足，但训练已完成，仍标记成功", userId);
                }
            } else if (huoStatus == 3) {
                // 提交即失败，不入库（避免脏数据）
                throw new ServiceException("声音复刻训练失败: " + res.getMessage());
            }
            // huoStatus == 1（训练中）：入库 status=1，由前端轮询 getCloneStatus 推进
            cloneTaskMapper.insert(task);
        } catch (IOException e) {
            log.error("火山声音复刻提交失败", e);
            throw new ServiceException("声音复刻提交失败: " + e.getMessage());
        }
        return task.getId();
    }

    @Override
    public VoiceCloneTaskVo getCloneStatus(Long userId, Long taskId) {
        VoiceCloneTask task = cloneTaskMapper.selectById(taskId);
        if (task == null || !task.getUserId().equals(userId)) {
            throw new ServiceException("任务不存在");
        }
        if (!"2".equals(task.getStatus()) && !"3".equals(task.getStatus())) {
            // V3 鉴权使用 X-Api-Key（与 TTS 同源）
            String apiKey = readConfig("voice.volcengine.apiKey");
            String statusUrl = readConfig("voice.volcengine.statusUrl", DEFAULT_STATUS_URL);
            try {
                VolcengineVoiceClient.VoiceCloneResult res = voiceClient.queryVoiceCloneStatus(statusUrl, apiKey, task.getSpeakerId());
                String newStatus = mapStatus(res.getStatus());
                if ("2".equals(newStatus) && !"2".equals(task.getStatus())) {
                    boolean ok = pointsService.deductVoiceClonePoints(userId, task.getSpeakerId());
                    if (!ok) {
                        log.warn("用户 {} 复刻积分不足，但训练已完成，仍标记成功", userId);
                    }
                    task.setDemoAudio(res.getDemoAudio());
                    if (res.getModelType() != 0) {
                        task.setModelType(res.getModelType());
                    }
                }
                task.setStatus(newStatus);
                cloneTaskMapper.updateById(task);
            } catch (IOException e) {
                log.error("查询声音复刻状态失败", e);
            }
        }
        return cloneTaskMapper.selectVoById(taskId);
    }

    private String mapStatus(int huoStatus) {
        return switch (huoStatus) {
            case 0 -> "1"; // 未发现 -> 提交
            case 1 -> "1"; // 训练中
            case 2 -> "2"; // 完成
            case 3 -> "3"; // 失败
            case 4 -> "2"; // active -> 成功
            default -> "1";
        };
    }

    private String readConfig(String key) {
        return configService.selectConfigByKey(key);
    }

    private String readConfig(String key, String def) {
        String v = readConfig(key);
        return StrUtil.isNotBlank(v) ? v : def;
    }

}
