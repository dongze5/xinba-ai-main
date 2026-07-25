package com.xinba.domain.entity.chat;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import com.xinba.common.tenant.core.TenantEntity;

import java.io.Serial;

/**
 * 首页热门作品配置对象 chat_hot_work
 *
 * @author xinba
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("chat_hot_work")
public class ChatHotWork extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 标题（卡片标题，如 插画/海报/头像/壁纸）
     */
    private String title;

    /**
     * 卡片底色（HEX，如 #22D386）
     */
    private String color;

    /**
     * 封面图 URL（展示用，可空）
     */
    private String cover;

    /**
     * 生成提示词（点击卡片后用此 prompt 生图）
     */
    private String prompt;

    /**
     * 生图比例（3:4/1:1/9:16/16:9）
     */
    private String ratio;

    /**
     * 跳转链接（可选，配置后点击直接跳转）
     */
    private String url;

    /**
     * 排序（升序）
     */
    private Integer sort;

    /**
     * 状态（Y=启用 N=停用）
     */
    private String status;

}
