package com.xinba.system.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.xinba.common.tenant.core.TenantEntity;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.Date;

/**
 * 积分充值订单对象 sys_points_order
 *
 * @author xinba
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("sys_points_order")
public class SysPointsOrder extends TenantEntity {

    /**
     * 订单ID
     */
    @TableId(value = "order_id")
    private Long orderId;

    /**
     * 商户订单号
     */
    private String outTradeNo;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 道具ID
     */
    private String productId;

    /**
     * 充值积分数
     */
    private Integer points;

    /**
     * 金额(单位:分)
     */
    private Integer amount;

    /**
     * 订单状态(PENDING待支付 SUCCESS成功 FAILED失败)
     */
    private String status;

    /**
     * 微信支付单号
     */
    private String transactionId;

    /**
     * 附加数据
     */
    private String attach;

    /**
     * 支付成功时间
     */
    private Date payTime;

    /**
     * 备注
     */
    private String remark;

}
