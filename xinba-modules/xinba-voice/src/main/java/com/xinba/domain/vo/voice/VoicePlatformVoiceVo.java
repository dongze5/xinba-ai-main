package com.xinba.domain.vo.voice;

import com.xinba.domain.entity.voice.VoicePlatformVoice;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 平台音色配置视图对象 voice_platform_voice
 *
 * @author xinba
 * @date 2026-07-28
 */
@Data
@AutoMapper(target = VoicePlatformVoice.class)
public class VoicePlatformVoiceVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long id;

    /**
     * 火山 voice_type
     */
    private String voiceType;

    /**
     * 展示名称
     */
    private String name;

    /**
     * 描述
     */
    private String description;

    /**
     * 音色头像
     */
    private String avatar;

    /**
     * 性别
     */
    private String gender;

    /**
     * 年龄阶段
     */
    private String age;

    /**
     * 代表Emoji
     */
    private String emoji;

    /**
     * 语种国旗
     */
    private String languageFlag;

    /**
     * 所属分类
     */
    private String category;

    /**
     * 试听音频链接
     */
    private String demoAudio;

    /**
     * 状态（0停用 1启用）
     */
    private String status;

    /**
     * 排序
     */
    private Long sort;

    /**
     * 备注
     */
    private String remark;

    /**
     * 创建时间
     */
    private Date createTime;

}
