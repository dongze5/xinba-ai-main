package com.xinba.domain.vo.chat;

import com.xinba.domain.entity.chat.ChatHotWork;
import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 首页热门作品配置视图对象 chat_hot_work
 *
 * @author xinba
 */
@Data
@ExcelIgnoreUnannotated
@AutoMapper(target = ChatHotWork.class)
public class ChatHotWorkVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @ExcelProperty(value = "主键")
    private Long id;

    /**
     * 标题
     */
    @ExcelProperty(value = "标题")
    private String title;

    /**
     * 卡片底色
     */
    @ExcelProperty(value = "卡片底色")
    private String color;

    /**
     * 封面图 URL
     */
    @ExcelProperty(value = "封面图")
    private String cover;

    /**
     * 生成提示词
     */
    @ExcelProperty(value = "生成提示词")
    private String prompt;

    /**
     * 生图比例
     */
    @ExcelProperty(value = "生图比例")
    private String ratio;

    /**
     * 跳转链接
     */
    @ExcelProperty(value = "跳转链接")
    private String url;

    /**
     * 排序
     */
    @ExcelProperty(value = "排序")
    private Integer sort;

    /**
     * 状态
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
