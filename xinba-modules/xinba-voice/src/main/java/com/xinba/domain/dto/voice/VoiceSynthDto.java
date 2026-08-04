package com.xinba.domain.dto.voice;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 语音合成请求
 *
 * @author xinba
 * @date 2026-07-28
 */
@Data
public class VoiceSynthDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 合成文本
     */
    @NotBlank(message = "合成文本不能为空")
    private String text;

    /**
     * 音色ID：平台音色为 voice_type，复刻音色为 speaker_id（S_ 开头）
     */
    @NotBlank(message = "音色ID不能为空")
    private String voiceId;

    /**
     * 是否试听（试听不扣积分、不存历史）
     */
    private boolean preview;

    /**
     * 语音指令（提示词），用于大模型语气情绪控制
     */
    private String prompt;

    /**
     * 语速 speech_rate：取值范围 [-50, 100]，100=2.0倍速，-50=0.5倍速，缺省 0（1.0倍速）
     */
    private Integer speechRate;

}
