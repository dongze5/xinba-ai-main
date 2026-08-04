package com.xinba.domain.entity.voice;

import com.xinba.common.tenant.core.TenantEntity;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 声音合成历史对象 voice_synth_history
 *
 * @author xinba
 * @date 2026-07-28
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("voice_synth_history")
public class VoiceSynthHistory extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 所属用户
     */
    private Long userId;

    /**
     * 音色类别：platform=平台音色 clone=复刻音色
     */
    private String voiceType;

    /**
     * 使用的音色ID（voice_type 或 speaker_id）
     */
    private String voiceId;

    /**
     * 音色名称（冗余展示）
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
     * 合成音频OSS地址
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
     * 删除标志（0代表存在 1代表删除）
     */
    @TableLogic
    private String delFlag;

    /**
     * 备注
     */
    private String remark;

    /**
     * 版本
     */
    @Version
    private Long version;

}
