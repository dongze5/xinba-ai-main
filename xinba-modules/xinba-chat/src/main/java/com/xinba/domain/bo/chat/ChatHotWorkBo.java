package com.xinba.domain.bo.chat;

import com.xinba.common.core.validate.AddGroup;
import com.xinba.common.core.validate.EditGroup;
import com.xinba.domain.entity.chat.ChatHotWork;
import com.xinba.common.mybatis.core.domain.BaseEntity;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import lombok.EqualsAndHashCode;
import jakarta.validation.constraints.*;

/**
 * 首页热门作品配置业务对象 chat_hot_work
 *
 * @author xinba
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = ChatHotWork.class, reverseConvertGenerate = false)
public class ChatHotWorkBo extends BaseEntity {

    /**
     * 主键
     */
    @NotNull(message = "主键不能为空", groups = { EditGroup.class })
    private Long id;

    /**
     * 标题（卡片标题）
     */
    @NotBlank(message = "标题不能为空", groups = { AddGroup.class, EditGroup.class })
    private String title;

    /**
     * 卡片底色（HEX，如 #22D386）
     */
    @NotBlank(message = "卡片底色不能为空", groups = { AddGroup.class, EditGroup.class })
    private String color;

    /**
     * 封面图 URL（展示用，可空）
     */
    private String cover;

    /**
     * 生成提示词（点击卡片后用此 prompt 生图）
     */
    @NotBlank(message = "生成提示词不能为空", groups = { AddGroup.class, EditGroup.class })
    private String prompt;

    /**
     * 生图比例（3:4/1:1/9:16/16:9）
     */
    @NotBlank(message = "生图比例不能为空", groups = { AddGroup.class, EditGroup.class })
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

    /**
     * 备注
     */
    private String remark;

}
