package com.xinba.domain.vo.chat;

import com.xinba.domain.entity.chat.ChatHomeBanner;
import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 首页轮播图配置视图对象 chat_home_banner
 *
 * @author xinba
 */
@Data
@ExcelIgnoreUnannotated
@AutoMapper(target = ChatHomeBanner.class)
public class ChatHomeBannerVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @ExcelProperty(value = "主键")
    private Long id;

    /**
     * 图片 URL
     */
    @ExcelProperty(value = "图片")
    private String image;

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