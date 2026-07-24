package com.xinba.domain.entity.chat;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import com.xinba.common.tenant.core.TenantEntity;

import java.io.Serial;

/**
 * 首页快捷入口配置对象 chat_quick_entry
 *
 * @author xinba
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("chat_quick_entry")
public class ChatQuickEntry extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 名称（卡片标题）
     */
    private String name;

    /**
     * 图标 class（如 i-carbon-chat，对应 UnoCSS）
     */
    private String icon;

    /**
     * 颜色（HEX，如 #22D386）
     */
    private String color;

    /**
     * 描述
     */
    @TableField("`desc`")
    private String desc;

    /**
     * 绑定的模型名称（关联 chat_model.model_name，字符串关联）
     */
    private String modelName;

    /**
     * 系统提示词（点击进入后的打招呼文案）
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

}