package com.xinba.system.domain.vo;

import com.xinba.system.domain.SysPointsLedger;
import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.util.Date;

/**
 * 积分流水视图对象 sys_points_ledger
 *
 * @author xinba
 */
@Data
@AutoMapper(target = SysPointsLedger.class)
public class SysPointsLedgerVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 流水ID
     */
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
     * 创建时间
     */
    private Date createTime;

}
