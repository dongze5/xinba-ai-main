package com.xinba.domain.vo.chat;

import com.xinba.domain.entity.chat.ChatWorkCollect;
import cn.idev.excel.annotation.ExcelIgnoreUnannotated;
import cn.idev.excel.annotation.ExcelProperty;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 作品收藏视图对象 chat_work_collect
 *
 * @author xinba
 */
@Data
@ExcelIgnoreUnannotated
@AutoMapper(target = ChatWorkCollect.class)
public class ChatWorkCollectVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @ExcelProperty(value = "主键")
    private Long id;

    /**
     * 作品ID
     */
    @ExcelProperty(value = "作品ID")
    private String workId;

    /**
     * 作品类型
     */
    @ExcelProperty(value = "作品类型")
    private String workType;

    /**
     * 作品标题（非表字段，按 work_type 补全展示用）
     */
    private String title;

    /**
     * 封面图 URL（非表字段，补全展示用）
     */
    private String cover;

    /**
     * 生成提示词（非表字段，补全展示用）
     */
    private String prompt;

    /**
     * 生图比例（非表字段，补全展示用）
     */
    private String ratio;

    /**
     * 卡片底色（非表字段，补全展示用）
     */
    private String color;

    /**
     * 创建时间
     */
    private Date createTime;
}
