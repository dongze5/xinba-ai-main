package com.xinba.system.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.xinba.common.tenant.core.TenantEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 积分套餐表 sys_points_package
 *
 * @author xinba
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_points_package")
public class SysPointsPackage extends TenantEntity {

    /**
     * 套餐ID
     */
    @TableId(value = "package_id")
    private Long packageId;

    /**
     * 道具ID（需与微信虚拟支付后台配置的道具一致，如 points_100）
     */
    private String productId;

    /**
     * 套餐名称
     */
    private String packageName;

    /**
     * 积分数
     */
    private Integer points;

    /**
     * 价格（单位：分）
     */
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
