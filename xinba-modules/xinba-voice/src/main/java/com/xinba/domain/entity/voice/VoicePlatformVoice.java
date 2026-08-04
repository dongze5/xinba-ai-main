package com.xinba.domain.entity.voice;

import com.xinba.common.tenant.core.TenantEntity;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serial;

/**
 * 平台音色配置对象 voice_platform_voice
 * 对应火山大模型平台音色（voice_type），由管理后台维护
 *
 * @author xinba
 * @date 2026-07-28
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("voice_platform_voice")
public class VoicePlatformVoice extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 火山 voice_type，如 zh_female_qingxin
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
