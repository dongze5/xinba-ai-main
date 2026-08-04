package com.xinba.domain.vo.voice;

import com.xinba.domain.entity.voice.VoiceSynthHistory;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 声音合成历史视图对象 voice_synth_history
 *
 * @author xinba
 * @date 2026-07-28
 */
@Data
@AutoMapper(target = VoiceSynthHistory.class)
public class VoiceSynthHistoryVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;

    private Long userId;

    /**
     * 音色类别
     */
    private String voiceType;

    /**
     * 使用的音色ID
     */
    private String voiceId;

    /**
     * 音色名称
     */
    private String voiceName;

    /**
     * 合成文本
     */
    private String text;

    /**
     * 语音指令（语气/情感控制，仅平台音色支持，可空）
     */
    private String prompt;

    /**
     * 语速 speech_rate：取值范围 [-50, 100]，100=2.0倍速，-50=0.5倍速，缺省 0（1.0倍速）
     */
    private Integer speechRate;

    /**
     * 合成音频地址
     */
    private String audioUrl;

    /**
     * 音频时长(毫秒)
     */
    private Long duration;

    /**
     * 消耗积分
     */
    private Integer costPoints;

    /**
     * 创建时间
     */
    private Date createTime;

}
