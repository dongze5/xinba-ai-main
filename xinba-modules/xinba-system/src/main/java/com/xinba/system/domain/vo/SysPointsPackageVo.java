package com.xinba.system.domain.vo;

import com.xinba.system.domain.SysPointsPackage;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 积分套餐视图对象 sys_points_package
 *
 * @author xinba
 */
@Data
@AutoMapper(target = SysPointsPackage.class)
public class SysPointsPackageVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 套餐ID
     */
    private Long packageId;

    /**
     * 道具ID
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

    /**
     * 创建时间
     */
    private Date createTime;

}
