package com.xinba.domain.entity.chat;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import com.xinba.common.tenant.core.TenantEntity;

import java.io.Serial;

/**
 * 首页轮播图配置对象 chat_home_banner
 * 用于小程序首页 CTA 卡片背景轮播：单图时直接展示，多图时横向滑动
 *
 * @author xinba
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("chat_home_banner")
public class ChatHomeBanner extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 图片 URL（必填，支持外链或 OSS）
     */
    private String image;

    /**
     * 跳转链接（可选，配置后点击卡片直接跳转）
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