package com.xinba.domain.bo.chat;

import com.xinba.common.core.validate.AddGroup;
import com.xinba.common.core.validate.EditGroup;
import com.xinba.domain.entity.chat.ChatWorkCollect;
import com.xinba.common.mybatis.core.domain.BaseEntity;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import lombok.EqualsAndHashCode;
import jakarta.validation.constraints.*;

/**
 * 作品收藏业务对象 chat_work_collect
 *
 * @author xinba
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = ChatWorkCollect.class, reverseConvertGenerate = false)
public class ChatWorkCollectBo extends BaseEntity {

    /**
     * 主键
     */
    @NotNull(message = "主键不能为空", groups = { EditGroup.class })
    private Long id;

    /**
     * 作品ID
     */
    @NotBlank(message = "作品ID不能为空", groups = { AddGroup.class })
    private String workId;

    /**
     * 作品类型（hot=热门作品 image=生成图，预留）
     */
    @NotBlank(message = "作品类型不能为空", groups = { AddGroup.class })
    private String workType;
}
