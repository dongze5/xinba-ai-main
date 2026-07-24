package com.xinba.domain.vo.chat;

import com.xinba.domain.entity.chat.ChatQuickEntry;
import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 首页快捷入口配置视图对象 chat_quick_entry
 *
 * @author xinba
 */
@Data
@ExcelIgnoreUnannotated
@AutoMapper(target = ChatQuickEntry.class)
public class ChatQuickEntryVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @ExcelProperty(value = "主键")
    private Long id;

    /**
     * 名称（卡片标题）
     */
    @ExcelProperty(value = "名称")
    private String name;

    /**
     * 图标 class
     */
    @ExcelProperty(value = "图标")
    private String icon;

    /**
     * 颜色
     */
    @ExcelProperty(value = "颜色")
    private String color;

    /**
     * 描述
     */
    @ExcelProperty(value = "描述")
    private String desc;

    /**
     * 绑定的模型名称（关联 chat_model.model_name）
     */
    @ExcelProperty(value = "绑定模型")
    private String modelName;

    /**
     * 系统提示词
     */
    @ExcelProperty(value = "系统提示词")
    private String systemPrompt;

    /**
     * 推荐芯片（竖线分隔）
     */
    @ExcelProperty(value = "推荐芯片")
    private String suggestChips;

    /**
     * 排序
     */
    @ExcelProperty(value = "排序")
    private Integer sort;

    /**
     * 状态（0=启用 1=停用）
     */
    @ExcelProperty(value = "状态")
    private String status;

    /**
     * 备注
     */
    @ExcelProperty(value = "备注")
    private String remark;

    /**
     * 创建时间
     */
    private Date createTime;

    /**
     * 更新时间
     */
    private Date updateTime;

}