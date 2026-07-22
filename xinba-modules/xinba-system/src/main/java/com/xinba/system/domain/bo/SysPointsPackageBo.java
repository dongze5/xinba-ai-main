package com.xinba.system.domain.bo;

import com.xinba.common.mybatis.core.domain.BaseEntity;
import com.xinba.system.domain.SysPointsPackage;
import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 积分套餐业务对象 sys_points_package
 *
 * @author xinba
 */
@Data
@EqualsAndHashCode(callSuper = true)
@AutoMapper(target = SysPointsPackage.class, reverseConvertGenerate = false)
public class SysPointsPackageBo extends BaseEntity {

    /**
     * 套餐ID
     */
    private Long packageId;

    /**
     * 道具ID
     */
    @NotBlank(message = "道具ID不能为空")
    @Size(max = 64, message = "道具ID不能超过{max}个字符")
    private String productId;

    /**
     * 套餐名称
     */
    @NotBlank(message = "套餐名称不能为空")
    @Size(max = 100, message = "套餐名称不能超过{max}个字符")
    private String packageName;

    /**
     * 积分数
     */
    @NotNull(message = "积分数不能为空")
    private Integer points;

    /**
     * 价格（单位：分）
     */
    @NotNull(message = "价格不能为空")
    private Integer price;

    /**
     * 显示排序
     */
    private Integer sort;

    /**
     * 状态（0正常 1停用）
     */
    private String status;

    /**
     * 备注
     */
    private String remark;

}
