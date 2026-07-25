package com.xinba.domain.entity.chat;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import lombok.EqualsAndHashCode;
import com.xinba.common.tenant.core.TenantEntity;

import java.io.Serial;

/**
 * 作品收藏对象 chat_work_collect
 *
 * @author xinba
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("chat_work_collect")
public class ChatWorkCollect extends TenantEntity {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "id")
    private Long id;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 作品ID（热门作品为 chat_hot_work.id；生成图暂未落库，预留）
     */
    private String workId;

    /**
     * 作品类型（hot=热门作品 image=生成图，预留）
     */
    private String workType;

    /**
     * 删除标志（0 代表存在 2 代表删除）
     */
    @TableLogic
    private String delFlag;

}
