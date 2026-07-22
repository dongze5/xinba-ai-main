package com.xinba.system.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.xinba.common.tenant.core.TenantEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 积分流水对象 sys_points_ledger
 *
 * @author xinba
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_points_ledger")
public class SysPointsLedger extends TenantEntity {

    /**
     * 流水ID
     */
    @TableId(value = "ledger_id")
    private Long ledgerId;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 类型(recharge充值 consume消费)
     */
    private String type;

    /**
     * 变动积分(正数为增加,负数为扣减)
     */
    private Integer points;

    /**
     * 变动后余额
     */
    private Long balance;

    /**
     * 标题
     */
    private String title;

    /**
     * 关联订单号
     */
    private String refOrderNo;

    /**
     * 备注
     */
    private String remark;

}
