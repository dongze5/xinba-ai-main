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
 * 声音复刻任务对象 voice_clone_task
 *
 * @author xinba
 * @date 2026-07-28
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("voice_clone_task")
public class VoiceCloneTask extends TenantEntity {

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
     * 音色名称（用户自定义）
     */
    private String name;

    /**
     * 火山音色代号（speaker_id，S_ 开头，对应控制台预创建的复刻音色，用于 TTS 的 speaker）
     */
    private String speakerId;

    /**
     * 训练状态：0提交 1训练中 2成功 3失败
     */
    private String status;

    /**
     * 训练成功后试听音频地址
     */
    private String demoAudio;

    /**
     * 复刻模型类型：1=ICL1.0 4=ICL2.0
     */
    private Integer modelType;

    /**
     * 上传的原始音频OSS地址（留档）
     */
    private String audioUrl;

    /**
     * 是否用户默认音色（0否 1是）
     */
    private String isDefault;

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
