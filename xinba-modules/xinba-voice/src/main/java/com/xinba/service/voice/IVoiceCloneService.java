package com.xinba.service.voice;

import com.xinba.domain.vo.voice.VoiceCloneTaskVo;

/**
 * 声音复刻服务
 *
 * @author xinba
 * @date 2026-07-28
 */
public interface IVoiceCloneService {

    /**
     * 提交复刻训练
     *
     * @return 训练任务ID
     */
    Long submitClone(Long userId, String name, byte[] audioBytes, String audioFormat);

    /**
     * 查询训练状态（代理火山，训练成功时扣复刻积分并落库）
     */
    VoiceCloneTaskVo getCloneStatus(Long userId, Long taskId);

}
