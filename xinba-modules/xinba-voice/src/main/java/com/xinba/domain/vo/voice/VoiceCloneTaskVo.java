package com.xinba.domain.vo.voice;

import com.xinba.domain.entity.voice.VoiceCloneTask;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 声音复刻任务视图对象 voice_clone_task
 *
 * @author xinba
 * @date 2026-07-28
 */
@Data
@AutoMapper(target = VoiceCloneTask.class)
public class VoiceCloneTaskVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;

    private Long userId;

    /**
     * 音色名称
     */
    private String name;

    /**
     * 火山音色ID（用于 TTS 的 speaker）
     */
    private String speakerId;

    /**
     * 训练状态：0提交 1训练中 2成功 3失败
     */
    private String status;

    /**
     * 试听音频地址
     */
    private String demoAudio;

    /**
     * 复刻模型类型
     */
    private Integer modelType;

    /**
     * 上传音频地址
     */
    private String audioUrl;

    /**
     * 是否默认音色
     */
    private String isDefault;

    /**
     * 创建时间
     */
    private Date createTime;

}
