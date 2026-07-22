package com.xinba.system.domain.bo;

import com.xinba.common.mybatis.core.domain.BaseEntity;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 管理员积分充值业务对象
 *
 * @author xinba
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class SysPointsRechargeBo extends BaseEntity {

    /**
     * 目标用户ID
     */
    @NotNull(message = "用户ID不能为空")
    private Long userId;

    /**
     * 充值积分数（正数）
     */
    @NotNull(message = "充值积分数不能为空")
    @Min(value = 1, message = "充值积分数必须大于0")
    private Integer points;

    /**
     * 备注
     */
    @Size(max = 200, message = "备注不能超过{max}个字符")
    private String remark;

}
