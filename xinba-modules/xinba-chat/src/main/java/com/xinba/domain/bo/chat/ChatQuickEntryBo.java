package com.xinba.domain.bo.chat;

import com.xinba.common.core.validate.AddGroup;
import com.xinba.common.core.validate.EditGroup;
import com.xinba.domain.entity.chat.ChatQuickEntry;
import com.xinba.common.mybatis.core.domain.BaseEntity;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import lombok.EqualsAndHashCode;
import jakarta.validation.constraints.*;

/**
 * 首页快捷入口配置业务对象 chat_quick_entry
 *
 * @author xinba
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = ChatQuickEntry.class, reverseConvertGenerate = false)
public class ChatQuickEntryBo extends BaseEntity {

    /**
     * 主键
     */
    @NotNull(message = "主键不能为空", groups = { EditGroup.class })
    private Long id;

    /**
     * 名称（卡片标题）
     */
    @NotBlank(message = "名称不能为空", groups = { AddGroup.class, EditGroup.class })
    private String name;

    /**
     * 图标 class（如 i-carbon-chat）
     */
    private String icon;

    /**
     * 颜色（HEX，如 #22D386）
     */
    private String color;

    /**
     * 描述
     */
    private String desc;

    /**
     * 绑定的模型名称（关联 chat_model.model_name）
     */
    private String modelName;

    /**
     * 系统提示词（打招呼文案）
     */
    private String systemPrompt;

    /**
     * 推荐芯片，竖线 | 分隔
     */
    private String suggestChips;

    /**
     * 排序（升序）
     */
    private Integer sort;

    /**
     * 状态（0=启用 1=停用）
     */
    private String status;

    /**
     * 备注
     */
    private String remark;

}