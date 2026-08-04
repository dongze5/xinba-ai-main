package com.xinba.service.voice;

import com.xinba.domain.vo.voice.VoiceCloneTaskVo;
import com.xinba.domain.vo.voice.VoicePlatformVoiceVo;
import com.xinba.domain.vo.voice.VoiceSynthHistoryVo;

import java.util.List;

/**
 * 语音合成服务
 *
 * @author xinba
 * @date 2026-07-28
 */
public interface IVoiceService {

    /**
     * 平台音色列表（管理后台维护，启用状态）
     */
    List<VoicePlatformVoiceVo> listPlatformVoices();

    /**
     * 手动同步火山引擎平台音色到本地数据库
     */
    void syncPlatformVoices();

    /**
     * 当前用户的复刻音色列表
     */
    List<VoiceCloneTaskVo> listMyVoices(Long userId);

    /**
     * 语音合成
     *
     * @param preview true=试听（不扣积分、不存历史）
     * @return 合成音频 OSS 地址
     */
    String synth(Long userId, String text, String voiceId, boolean preview, String prompt, Integer speechRate);

    /**
     * 合成历史
     */
    List<VoiceSynthHistoryVo> listSynthHistory(Long userId);

    /**
     * 设置用户默认音色
     */
    boolean setDefaultVoice(Long userId, Long taskId);

    /**
     * 重命名音色
     */
    boolean renameVoice(Long userId, Long taskId, String name);

    /**
     * 删除音色
     */
    boolean deleteVoice(Long userId, Long taskId);

    /**
     * 删除合成历史记录
     */
    boolean deleteSynthHistory(Long userId, Long id);

}
