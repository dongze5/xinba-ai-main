package com.xinba.domain.bo.chat;

import com.xinba.common.core.validate.AddGroup;
import com.xinba.common.core.validate.EditGroup;
import com.xinba.domain.entity.chat.ChatHomeBanner;
import com.xinba.common.mybatis.core.domain.BaseEntity;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import lombok.EqualsAndHashCode;
import jakarta.validation.constraints.*;

/**
 * 首页轮播图配置业务对象 chat_home_banner
 *
 * @author xinba
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = ChatHomeBanner.class, reverseConvertGenerate = false)
public class ChatHomeBannerBo extends BaseEntity {

    /**
     * 主键
     */
    @NotNull(message = "主键不能为空", groups = { EditGroup.class })
    private Long id;

    /**
     * 图片 URL（必填，支持外链或 OSS）
     */
    @NotBlank(message = "图片不能为空", groups = { AddGroup.class, EditGroup.class })
    private String image;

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

    /**
     * 备注
     */
    private String remark;

}