package com.xinba.service.voice.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xinba.common.core.exception.ServiceException;
import com.xinba.common.oss.entity.UploadResult;
import com.xinba.common.oss.factory.OssFactory;
import com.xinba.common.tenant.helper.TenantHelper;
import com.xinba.domain.entity.voice.VoiceCloneTask;
import com.xinba.domain.entity.voice.VoicePlatformVoice;
import com.xinba.domain.entity.voice.VoiceSynthHistory;
import com.xinba.domain.vo.voice.VoiceCloneTaskVo;
import com.xinba.domain.vo.voice.VoicePlatformVoiceVo;
import com.xinba.domain.vo.voice.VoiceSynthHistoryVo;
import com.xinba.mapper.voice.VoiceCloneTaskMapper;
import com.xinba.mapper.voice.VoicePlatformVoiceMapper;
import com.xinba.mapper.voice.VoiceSynthHistoryMapper;
import com.xinba.service.voice.IVoiceService;
import com.xinba.config.VolcengineVoiceClient;
import com.xinba.system.service.ISysConfigService;
import com.xinba.system.service.ISysPointsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * 语音合成服务实现
 *
 * @author xinba
 * @date 2026-07-28
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class VoiceServiceImpl implements IVoiceService {

    private final VoiceSynthHistoryMapper synthHistoryMapper;
    private final VoiceCloneTaskMapper cloneTaskMapper;
    private final VoicePlatformVoiceMapper platformVoiceMapper;
    private final ISysConfigService configService;
    private final ISysPointsService pointsService;
    private final VolcengineVoiceClient voiceClient;

    private static final String DEFAULT_TTS_URL = "https://openspeech.bytedance.com/api/v3/tts/unidirectional";

    @Override
    public List<VoicePlatformVoiceVo> listPlatformVoices() {
        // 平台字典 SYS_NORMAL_DISABLE: 0=正常(启用) 1=停用 —— 只返回正常启用的音色
        return TenantHelper.ignore(() -> platformVoiceMapper.selectVoList(
                Wrappers.lambdaQuery(new VoicePlatformVoice())
                        .eq(VoicePlatformVoice::getStatus, "0")
                        .orderByAsc(VoicePlatformVoice::getSort)));
    }

    @Override
    public void syncPlatformVoices() {
        String ak = readConfig("voice.volcengine.accessKey");
        String sk = readConfig("voice.volcengine.secretKey");
        if (cn.hutool.core.util.StrUtil.isBlank(ak) || cn.hutool.core.util.StrUtil.isBlank(sk)) {
            throw new ServiceException("同步失败，请先在【参数设置】中配置火山 AK/SK");
        }
        try {
            log.info("【语音合成】管理员手动触发音色同步，开始从火山拉取...");
            List<Map<String, Object>> speakers = voiceClient.listSpeakers(ak, sk);
            if (cn.hutool.core.collection.CollUtil.isNotEmpty(speakers)) {
                for (Map<String, Object> sp : speakers) {
                    String voiceType = (String) sp.get("voiceType");
                    String trialUrl = (String) sp.get("trialUrl");
                    String name = (String) sp.get("name");
                    String desc = (String) sp.get("description");
                    if (cn.hutool.core.util.StrUtil.isNotBlank(voiceType) && cn.hutool.core.util.StrUtil.isNotBlank(trialUrl)) {
                        final String targetVoiceType = voiceType;
                        String avatar = (String) sp.get("avatar");
                        String gender = (String) sp.get("gender");
                        String age = (String) sp.get("age");
                        String emoji = (String) sp.get("emoji");
                        String languageFlag = (String) sp.get("languageFlag");
                        String category = (String) sp.get("category");

                        VoicePlatformVoice localVoice = TenantHelper.ignore(() -> platformVoiceMapper.selectOne(
                                Wrappers.lambdaQuery(new VoicePlatformVoice())
                                        .eq(VoicePlatformVoice::getVoiceType, targetVoiceType)));
                        if (localVoice != null) {
                            localVoice.setDemoAudio(trialUrl);
                            localVoice.setAvatar(avatar);
                            localVoice.setGender(gender);
                            localVoice.setAge(age);
                            localVoice.setEmoji(emoji);
                            localVoice.setLanguageFlag(languageFlag);
                            localVoice.setCategory(category);
                            if (cn.hutool.core.util.StrUtil.isBlank(localVoice.getDescription())) {
                                localVoice.setDescription(desc);
                            }
                            final VoicePlatformVoice updateItem = localVoice;
                            TenantHelper.ignore(() -> platformVoiceMapper.updateById(updateItem));
                        } else {
                            VoicePlatformVoice newVoice = new VoicePlatformVoice();
                            newVoice.setVoiceType(voiceType);
                            newVoice.setName(name);
                            newVoice.setDescription(desc);
                            newVoice.setAvatar(avatar);
                            newVoice.setGender(gender);
                            newVoice.setAge(age);
                            newVoice.setEmoji(emoji);
                            newVoice.setLanguageFlag(languageFlag);
                            newVoice.setCategory(category);
                            newVoice.setDemoAudio(trialUrl);
                            newVoice.setStatus("0");
                            newVoice.setSort(99L);
                            final VoicePlatformVoice insertItem = newVoice;
                            TenantHelper.ignore(() -> platformVoiceMapper.insert(insertItem));
                        }
                    }
                }
                log.info("【语音合成】管理员手动触发火山音色同步完成，条数: {}", speakers.size());
            }
        } catch (ServiceException e) {
            throw e;
        } catch (Exception e) {
            log.error("【语音合成】同步火山音色发生未知异常: {}", e.getMessage(), e);
            throw new ServiceException("同步火山音色失败: " + e.getMessage());
        }
    }

    @Override
    public List<VoiceCloneTaskVo> listMyVoices(Long userId) {
        return cloneTaskMapper.selectVoList(
                Wrappers.lambdaQuery(new VoiceCloneTask())
                        .eq(VoiceCloneTask::getUserId, userId)
                        .orderByDesc(VoiceCloneTask::getId));
    }

    @Override
    public String synth(Long userId, String text, String voiceId, boolean preview, String prompt, Integer speechRate) {
        if (StrUtil.isBlank(text) || StrUtil.isBlank(voiceId)) {
            throw new ServiceException("文本或音色不能为空");
        }
        // 克隆音色（控制台预创建复刻音色，如 S_1EJE2sq02；兼容旧 xinba 前缀数据）以 "S_"/"xinba" 开头；平台音色（zh_ 等）不以 S_/xinba 开头
        boolean isPlatform = !voiceId.startsWith("S_") && !voiceId.startsWith("xinba");
        String resourceId = isPlatform ? "seed-tts-2.0" : "seed-icl-2.0";
        String apiKey = readConfig("voice.volcengine.apiKey");
        log.info("【语音合成调试】当前从数据库读取到的 apiKey 值为: [{}......{}]",
                apiKey != null && apiKey.length() > 6 ? apiKey.substring(0, 6) : "null",
                apiKey != null && apiKey.length() > 6 ? apiKey.substring(apiKey.length() - 6) : "null");
        String ttsUrl = readConfig("voice.volcengine.ttsUrl", DEFAULT_TTS_URL);

        int cost = 0;
        if (!preview) {
            String perChar = readConfig("ai.voice.points.per.char");
            int ppc = StrUtil.isNotBlank(perChar) ? Integer.parseInt(perChar) : 1;
            cost = Math.max(1, ppc * text.length());
            Long currentPoints = pointsService.getBalance(userId);
            if (currentPoints == null || currentPoints < cost) {
                throw new ServiceException("积分不足，无法合成语音");
            }
        }

        byte[] audio;
        try {
            audio = voiceClient.synth(ttsUrl, apiKey, resourceId, voiceId, text, prompt, speechRate);
        } catch (IOException e) {
            log.error("火山语音合成失败", e);
            throw new ServiceException("语音合成失败: " + e.getMessage());
        }

        String audioUrl;
        try {
            UploadResult uploadResult = OssFactory.instance().uploadSuffix(audio, ".mp3", "audio/mpeg");
            audioUrl = uploadResult.getUrl();
        } catch (Exception e) {
            log.error("合成音频上传OSS失败", e);
            throw new ServiceException("合成音频存储失败");
        }

        if (!preview) {
            // 合成与 OSS 存储确认成功后，再实际扣除积分并写入历史记录
            boolean ok = pointsService.deductVoicePoints(userId, text.length(), voiceId, text);
            if (!ok) {
                throw new ServiceException("积分不足，无法扣除积分");
            }
            VoiceSynthHistory history = new VoiceSynthHistory();
            history.setUserId(userId);
            history.setVoiceType(isPlatform ? "platform" : "clone");
            history.setVoiceId(voiceId);
            history.setVoiceName(resolveVoiceName(voiceId, isPlatform));
            history.setText(text);
            history.setPrompt(prompt);
            history.setSpeechRate(speechRate);
            history.setAudioUrl(audioUrl);
            history.setCostPoints(cost);
            synthHistoryMapper.insert(history);
        }
        return audioUrl;
    }

    @Override
    public List<VoiceSynthHistoryVo> listSynthHistory(Long userId) {
        return synthHistoryMapper.selectVoList(
                Wrappers.lambdaQuery(new VoiceSynthHistory())
                        .eq(VoiceSynthHistory::getUserId, userId)
                        .orderByDesc(VoiceSynthHistory::getId));
    }

    @Override
    public boolean setDefaultVoice(Long userId, Long taskId) {
        VoiceCloneTask task = cloneTaskMapper.selectById(taskId);
        if (task == null || !task.getUserId().equals(userId)) {
            throw new ServiceException("音色不存在");
        }
        cloneTaskMapper.update(null, Wrappers.lambdaUpdate(new VoiceCloneTask())
                .eq(VoiceCloneTask::getUserId, userId)
                .set(VoiceCloneTask::getIsDefault, "0"));
        task.setIsDefault("1");
        return cloneTaskMapper.updateById(task) > 0;
    }

    @Override
    public boolean renameVoice(Long userId, Long taskId, String name) {
        VoiceCloneTask task = cloneTaskMapper.selectById(taskId);
        if (task == null || !task.getUserId().equals(userId)) {
            throw new ServiceException("音色不存在");
        }
        task.setName(name);
        return cloneTaskMapper.updateById(task) > 0;
    }

    @Override
    public boolean deleteVoice(Long userId, Long taskId) {
        VoiceCloneTask task = cloneTaskMapper.selectById(taskId);
        if (task == null || !task.getUserId().equals(userId)) {
            throw new ServiceException("音色不存在");
        }
        return cloneTaskMapper.deleteById(taskId) > 0;
    }

    private String resolveVoiceName(String voiceId, boolean isPlatform) {
        if (isPlatform) {
            VoicePlatformVoice v = TenantHelper.ignore(() -> platformVoiceMapper.selectOne(
                    Wrappers.lambdaQuery(new VoicePlatformVoice()).eq(VoicePlatformVoice::getVoiceType, voiceId)));
            return v != null ? v.getName() : voiceId;
        }
        VoiceCloneTask t = cloneTaskMapper.selectOne(
                Wrappers.lambdaQuery(new VoiceCloneTask()).eq(VoiceCloneTask::getSpeakerId, voiceId));
        return t != null ? t.getName() : voiceId;
    }

    private String readConfig(String key) {
        return configService.selectConfigByKey(key);
    }

    private String readConfig(String key, String def) {
        String v = readConfig(key);
        return StrUtil.isNotBlank(v) ? v : def;
    }

    @Override
    public boolean deleteSynthHistory(Long userId, Long id) {
        if (id == null) {
            return false;
        }
        return synthHistoryMapper.delete(Wrappers.lambdaQuery(new VoiceSynthHistory())
                .eq(VoiceSynthHistory::getUserId, userId)
                .eq(VoiceSynthHistory::getId, id)) > 0;
    }

}
