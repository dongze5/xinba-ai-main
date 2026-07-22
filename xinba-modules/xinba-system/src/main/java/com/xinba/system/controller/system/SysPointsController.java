package com.xinba.system.controller.system;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.xinba.common.core.domain.R;
import com.xinba.common.idempotent.annotation.RepeatSubmit;
import com.xinba.common.log.annotation.Log;
import com.xinba.common.log.enums.BusinessType;
import com.xinba.common.web.core.BaseController;
import com.xinba.system.domain.bo.SysPointsRechargeBo;
import com.xinba.system.service.ISysPointsService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 积分管理（管理员手动充值）
 *
 * @author xinba
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/system/points")
public class SysPointsController extends BaseController {

    private final ISysPointsService pointsService;

    /**
     * 管理员手动为用户充值积分（无需支付）
     */
    @SaCheckPermission("system:points:recharge")
    @Log(title = "积分充值", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PostMapping("/recharge")
    public R<Void> recharge(@Validated @RequestBody SysPointsRechargeBo bo) {
        pointsService.adminRecharge(bo.getUserId(), bo.getPoints(), bo.getRemark());
        return R.ok();
    }
}
