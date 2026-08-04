package com.xinba.domain.bo.voice;

import com.xinba.common.core.validate.AddGroup;
import com.xinba.common.core.validate.EditGroup;
import com.xinba.common.mybatis.core.domain.BaseEntity;
import com.xinba.domain.entity.voice.VoicePlatformVoice;
import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 平台音色业务对象 voice_platform_voice
 *
 * @author xinba
 * @date 2026-07-28
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = VoicePlatformVoice.class, reverseConvertGenerate = false)
public class VoicePlatformVoiceBo extends BaseEntity {

    /**
     * 主键
     */
    @NotNull(message = "主键不能为空", groups = {EditGroup.class})
    private Long id;

    /**
     * 火山 voice_type
     */
    @NotBlank(message = "voice_type不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 100, message = "voice_type不能超过{max}个字符")
    private String voiceType;

    /**
     * 展示名称
     */
    @NotBlank(message = "展示名称不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 100, message = "展示名称不能超过{max}个字符")
    private String name;

    /**
     * 描述
     */
    @Size(max = 500, message = "描述不能超过{max}个字符")
    private String description;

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

}
