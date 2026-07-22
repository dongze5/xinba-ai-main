package com.xinba.system.domain.vo;

import com.xinba.system.domain.SysPointsOrder;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 积分充值订单视图对象 sys_points_order
 *
 * @author xinba
 */
@Data
@AutoMapper(target = SysPointsOrder.class)
public class SysPointsOrderVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 订单ID
     */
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
     * 创建时间
     */
    private Date createTime;

}
