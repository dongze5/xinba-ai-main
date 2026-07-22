package com.xinba.controller;

import cn.dev33.satoken.annotation.SaIgnore;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.xinba.system.service.ISysPointsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;

/**
 * 微信虚拟支付回调（通过小程序「消息推送」通道接收）
 * <p>
 * 需在小程序后台「开发管理-开发设置-消息推送」配置：
 * URL: https://miniapp.xinbatech.com/api/wxpay/notify
 * Token: 与 application.yml 的 wechat.xpay.notify-token 一致
 * 数据格式: 建议先用明文模式联调
 *
 * @author xinba
 */
@Slf4j
@SaIgnore
@RequiredArgsConstructor
@RestController
@RequestMapping("/wxpay")
public class WxNotifyController {

    private final ISysPointsService pointsService;

    @Value("${wechat.xpay.notify-token:}")
    private String notifyToken;

    /**
     * 消息推送 URL 有效性验证（微信首次配置时发起 GET 请求）
     */
    @GetMapping("/notify")
    public String verify(@RequestParam(value = "signature", required = false) String signature,
                         @RequestParam(value = "timestamp", required = false) String timestamp,
                         @RequestParam(value = "nonce", required = false) String nonce,
                         @RequestParam(value = "echostr", required = false) String echostr) {
        if (checkSignature(signature, timestamp, nonce)) {
            return echostr;
        }
        log.warn("消息推送验签失败: signature={}, timestamp={}, nonce={}", signature, timestamp, nonce);
        return "";
    }

    /**
     * 接收消息推送事件，处理虚拟支付发货通知
     */
    @PostMapping("/notify")
    public String notify(@RequestParam(value = "signature", required = false) String signature,
                         @RequestParam(value = "timestamp", required = false) String timestamp,
                         @RequestParam(value = "nonce", required = false) String nonce,
                         @RequestBody String body) {
        log.info("收到微信消息推送: body={}", body);

        // 验签（配置了 token 时校验）
        if (StrUtil.isNotBlank(notifyToken) && !checkSignature(signature, timestamp, nonce)) {
            log.warn("消息推送验签失败，已忽略");
            return "fail";
        }

        try {
            JSONObject json = JSONUtil.parseObj(body);
            String event = json.getStr("Event");
            if ("xpay_goods_deliver_notify".equals(event)) {
                String outTradeNo = json.getStr("OutTradeNo");
                String transactionId = extractTransactionId(json);
                if (StrUtil.isNotBlank(outTradeNo)) {
                    pointsService.handleDeliverNotify(outTradeNo, transactionId);
                } else {
                    log.warn("xpay_goods_deliver_notify 缺少 OutTradeNo: {}", body);
                }
            } else {
                log.info("忽略非发货通知事件: {}", event);
            }
        } catch (Exception e) {
            // 记录异常但返回 success，避免微信反复重试导致日志爆炸；入账有幂等保护
            log.error("处理虚拟支付回调异常: {}", body, e);
        }
        return "success";
    }

    /**
     * 从回调报文中提取微信支付单号（兼容不同字段命名）
     */
    private String extractTransactionId(JSONObject json) {
        JSONObject payInfo = json.getJSONObject("WeChatPayInfo");
        if (payInfo != null) {
            String tid = payInfo.getStr("TransactionId");
            if (StrUtil.isBlank(tid)) {
                tid = payInfo.getStr("transaction_id");
            }
            return tid;
        }
        String tid = json.getStr("TransactionId");
        return StrUtil.isBlank(tid) ? json.getStr("transaction_id") : tid;
    }

    /**
     * 消息推送签名校验：signature = sha1(sort([token, timestamp, nonce]))
     */
    private boolean checkSignature(String signature, String timestamp, String nonce) {
        if (StrUtil.hasBlank(signature, timestamp, nonce) || StrUtil.isBlank(notifyToken)) {
            // 未配置 token 时不强制验签（仅联调阶段）
            return StrUtil.isBlank(notifyToken);
        }
        String[] arr = {notifyToken, timestamp, nonce};
        Arrays.sort(arr);
        String computed = DigestUtil.sha1Hex(String.join("", arr));
        return computed.equalsIgnoreCase(signature);
    }
}
