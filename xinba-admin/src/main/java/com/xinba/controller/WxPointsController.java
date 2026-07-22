package com.xinba.controller;

import cn.dev33.satoken.annotation.SaIgnore;
import cn.dev33.satoken.stp.StpUtil;
import com.xinba.common.core.domain.R;
import com.xinba.common.mybatis.core.page.PageQuery;
import com.xinba.common.mybatis.core.page.TableDataInfo;
import com.xinba.common.satoken.utils.LoginHelper;
import com.xinba.system.domain.bo.SysPointsPackageBo;
import com.xinba.system.domain.vo.SysPointsLedgerVo;
import com.xinba.system.domain.vo.SysPointsOrderVo;
import com.xinba.system.domain.vo.SysPointsPackageVo;
import com.xinba.system.service.ISysPointsPackageService;
import com.xinba.system.service.ISysPointsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 小程序积分（微信虚拟支付）接口
 *
 * @author xinba
 */
@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/points")
public class WxPointsController {

    private final ISysPointsService pointsService;
    private final ISysPointsPackageService pointsPackageService;

    /**
     * 查询上架中的积分套餐（小程序充值弹窗展示用，无需登录）
     */
    @SaIgnore
    @GetMapping("/packages")
    public R<List<SysPointsPackageVo>> packages() {
        SysPointsPackageBo bo = new SysPointsPackageBo();
        bo.setStatus("0");
        return R.ok(pointsPackageService.selectPointsPackageList(bo));
    }

    /**
     * 创建积分充值订单，返回前端调起 wx.requestVirtualPayment 所需参数
     * body: { "productId": "points_100", "code": "wx.login 获取的临时凭证" }
     */
    @PostMapping("/order/create")
    public R<Map<String, Object>> createOrder(@RequestBody Map<String, String> body) {
        StpUtil.checkLogin();
        String productId = body.get("productId");
        String code = body.get("code");
        Long userId = LoginHelper.getUserId();
        return R.ok(pointsService.createOrder(userId, productId, code));
    }

    /**
     * 待支付订单继续支付，复用原订单重新签名，返回调起 wx.requestVirtualPayment 所需参数
     * body: { "outTradeNo": "商户订单号", "code": "wx.login 获取的临时凭证" }
     */
    @PostMapping("/order/repay")
    public R<Map<String, Object>> repayOrder(@RequestBody Map<String, String> body) {
        StpUtil.checkLogin();
        String outTradeNo = body.get("outTradeNo");
        String code = body.get("code");
        Long userId = LoginHelper.getUserId();
        return R.ok(pointsService.repayOrder(userId, outTradeNo, code));
    }

    /**
     * 查询当前用户积分余额
     */
    @GetMapping("/balance")
    public R<Map<String, Object>> balance() {
        StpUtil.checkLogin();
        Long userId = LoginHelper.getUserId();
        Map<String, Object> map = new HashMap<>();
        map.put("points", pointsService.getBalance(userId));
        return R.ok(map);
    }

    /**
     * 查询当前用户积分流水（支持分页，包含 pageNum, pageSize）
     */
    @GetMapping("/ledger")
    public R<TableDataInfo<SysPointsLedgerVo>> ledger(PageQuery pageQuery) {
        StpUtil.checkLogin();
        Long userId = LoginHelper.getUserId();
        return R.ok(pointsService.getLedger(userId, pageQuery));
    }

    /**
     * 查询当前用户充值记录（支持分页，包含 pageNum, pageSize）
     */
    @GetMapping("/order/list")
    public R<TableDataInfo<SysPointsOrderVo>> rechargeRecords(PageQuery pageQuery) {
        StpUtil.checkLogin();
        Long userId = LoginHelper.getUserId();
        return R.ok(pointsService.getRechargeRecords(userId, pageQuery));
    }

    /**
     * 查询订单状态（前端支付完成后轮询确认到账）
     */
    @GetMapping("/order/status")
    public R<Map<String, Object>> orderStatus(@RequestParam String outTradeNo) {
        StpUtil.checkLogin();
        Map<String, Object> map = new HashMap<>();
        map.put("status", pointsService.getOrderStatus(outTradeNo));
        return R.ok(map);
    }
}
