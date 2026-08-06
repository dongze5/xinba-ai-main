package com.xinba.system.service.impl;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.HMac;
import cn.hutool.crypto.digest.HmacAlgorithm;
import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.xinba.common.core.exception.ServiceException;
import com.xinba.common.mybatis.core.page.PageQuery;
import com.xinba.common.mybatis.core.page.TableDataInfo;
import com.xinba.common.redis.utils.RedisUtils;
import com.xinba.common.satoken.utils.LoginHelper;
import com.xinba.common.mybatis.helper.DataPermissionHelper;
import com.xinba.common.tenant.helper.TenantHelper;
import com.xinba.system.domain.SysPointsLedger;
import com.xinba.system.domain.SysPointsOrder;
import com.xinba.system.domain.SysUser;
import com.xinba.system.domain.vo.SysPointsLedgerVo;
import com.xinba.system.domain.vo.SysPointsOrderVo;
import com.xinba.system.domain.vo.SysPointsPackageVo;
import com.xinba.system.mapper.SysPointsLedgerMapper;
import com.xinba.system.mapper.SysPointsOrderMapper;
import com.xinba.system.mapper.SysUserMapper;
import com.xinba.system.service.ISysConfigService;
import com.xinba.system.service.ISysPointsPackageService;
import com.xinba.system.service.ISysPointsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 积分（微信虚拟支付，道具直购模式）服务实现
 *
 * @author xinba
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class SysPointsServiceImpl implements ISysPointsService {

    private final SysPointsOrderMapper orderMapper;
    private final SysPointsLedgerMapper ledgerMapper;
    private final SysUserMapper sysUserMapper;
    private final ISysPointsPackageService pointsPackageService;
    private final ISysConfigService configService;

    @Value("${wechat.xpay.offer-id:}")
    private String offerId;

    @Value("${wechat.xpay.app-key:}")
    private String appKey;

    @Value("${wechat.xpay.env:0}")
    private Integer env;

    @Value("${wechat.xcx.appid:}")
    private String xcxAppid;

    @Value("${wechat.xcx.secret:}")
    private String xcxSecret;

    /** 用于 signData 序列化（LinkedHashMap 保证字段顺序，签名串与前端对象序列化结果一致） */
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    /** 微信 access_token 缓存 key（与 WxUserController 共享） */
    private static final String WX_TOKEN_CACHE_KEY = "wx:xcx:access_token";
    private static final String WX_TOKEN_URL = "https://api.weixin.qq.com/cgi-bin/token?grant_type=client_credential&appid=%s&secret=%s";
    private static final String WX_QUERY_ORDER_URL = "https://api.weixin.qq.com/xpay/query_order?access_token=%s&pay_sig=%s";
    private static final String WX_QUERY_ORDER_URI = "/xpay/query_order";

    /** 订单状态（与微信虚拟支付状态对齐） */
    private static final String STATUS_CREATED   = "1"; // 订单创建成功
    private static final String STATUS_PAID      = "2"; // 已支付，待发货
    private static final String STATUS_DELIVERING = "3"; // 发货中
    private static final String STATUS_DELIVERED = "4"; // 已发货
    private static final String STATUS_REFUNDED  = "5"; // 已退款
    private static final String STATUS_CLOSED    = "6"; // 已关闭

    @Override
    public Map<String, Object> createOrder(Long userId, String productId, String wxCode) {
        // 套餐及价格从数据库读取（管理后台可配置），价格以后端为准防止前端篡改
        SysPointsPackageVo pkg = pointsPackageService.selectEnabledByProductId(productId);
        if (pkg == null) {
            throw new ServiceException("无效的积分套餐或套餐已停用: " + productId);
        }
        if (StrUtil.isBlank(offerId) || StrUtil.isBlank(appKey)) {
            throw new ServiceException("虚拟支付未配置 offerId 或 appKey，请检查 application.yml 的 wechat.xpay");
        }
        // 支付签名需要 session_key，统一由 resolveSessionKey 获取（优先实时换取，回退缓存）
        String sessionKey = resolveSessionKey(userId, wxCode);

        int points = pkg.getPoints();
        int amount = pkg.getPrice();
        String outTradeNo = "XB" + IdUtil.getSnowflakeNextIdStr();

        // 1. 落库订单（待支付）
        SysPointsOrder order = new SysPointsOrder();
        order.setOrderId(IdUtil.getSnowflakeNextId());
        order.setOutTradeNo(outTradeNo);
        order.setUserId(userId);
        order.setProductId(productId);
        order.setPoints(points);
        order.setAmount(amount);
        order.setStatus(STATUS_CREATED);
        order.setAttach(String.valueOf(userId));
        orderMapper.insert(order);

        // 2. 组装签名参数并返回（复用统一签名逻辑）
        return buildPaymentParams(order, sessionKey);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void handleDeliverNotify(String outTradeNo, String transactionId) {
        // 回调用无登录态，忽略租户过滤和数据权限（SysUserMapper 有 @DataPermission，会触发 NotLoginException）
        TenantHelper.ignore(() -> DataPermissionHelper.ignore(() -> doHandleDeliverNotify(outTradeNo, transactionId)));
    }

    private void doHandleDeliverNotify(String outTradeNo, String transactionId) {
        // 幂等：仅当订单从 1(创建) -> 4(已发货) 成功时才入账，重复回调直接返回
        int rows = orderMapper.update(null, Wrappers.<SysPointsOrder>lambdaUpdate()
            .eq(SysPointsOrder::getOutTradeNo, outTradeNo)
            .eq(SysPointsOrder::getStatus, STATUS_CREATED)
            .set(SysPointsOrder::getStatus, STATUS_DELIVERED)
            .set(SysPointsOrder::getTransactionId, transactionId)
            .set(SysPointsOrder::getPayTime, new Date()));
        if (rows == 0) {
            log.info("订单 {} 已处理或不存在，跳过入账", outTradeNo);
            return;
        }

        SysPointsOrder order = orderMapper.selectOne(new LambdaQueryWrapper<SysPointsOrder>()
            .eq(SysPointsOrder::getOutTradeNo, outTradeNo));
        if (order == null) {
            return;
        }

        // 原子增加积分
        sysUserMapper.update(null, Wrappers.<SysUser>lambdaUpdate()
            .eq(SysUser::getUserId, order.getUserId())
            .setSql("points = IFNULL(points, 0) + " + order.getPoints()));

        // 查询最新余额用于流水
        SysUser user = sysUserMapper.selectById(order.getUserId());
        long balance = user != null && user.getPoints() != null ? user.getPoints() : 0L;

        // 记录充值流水
        SysPointsLedger ledger = new SysPointsLedger();
        ledger.setLedgerId(IdUtil.getSnowflakeNextId());
        ledger.setUserId(order.getUserId());
        ledger.setType("recharge");
        ledger.setPoints(order.getPoints());
        ledger.setBalance(balance);
        ledger.setTitle("积分充值 " + order.getPoints() + " 积分");
        ledger.setRefOrderNo(outTradeNo);
        ledgerMapper.insert(ledger);

        log.info("用户 {} 充值成功，订单 {}，积分 +{}，当前余额 {}", order.getUserId(), outTradeNo, order.getPoints(), balance);
    }

    @Override
    public Long getBalance(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null || user.getPoints() == null) {
            return 0L;
        }
        return user.getPoints();
    }

    @Override
    public TableDataInfo<SysPointsLedgerVo> getLedger(Long userId, PageQuery pageQuery) {
        Page<SysPointsLedgerVo> page = ledgerMapper.selectVoPage(pageQuery.build(), new LambdaQueryWrapper<SysPointsLedger>()
            .eq(SysPointsLedger::getUserId, userId)
            .orderByDesc(SysPointsLedger::getCreateTime));
        return TableDataInfo.build(page);
    }

    @Override
    public TableDataInfo<SysPointsOrderVo> getRechargeRecords(Long userId, PageQuery pageQuery) {
        Page<SysPointsOrderVo> page = orderMapper.selectVoPage(pageQuery.build(), new LambdaQueryWrapper<SysPointsOrder>()
            .eq(SysPointsOrder::getUserId, userId)
            .orderByDesc(SysPointsOrder::getCreateTime));
        return TableDataInfo.build(page);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> repayOrder(Long userId, String outTradeNo, String wxCode) {
        if (StrUtil.isBlank(offerId) || StrUtil.isBlank(appKey)) {
            throw new ServiceException("虚拟支付未配置 offerId 或 appKey，请检查 application.yml 的 wechat.xpay");
        }
        SysPointsOrder order = orderMapper.selectOne(new LambdaQueryWrapper<SysPointsOrder>()
            .eq(SysPointsOrder::getOutTradeNo, outTradeNo));
        if (order == null || !order.getUserId().equals(userId)) {
            throw new ServiceException("订单不存在");
        }
        if (!STATUS_CREATED.equals(order.getStatus())) {
            throw new ServiceException("该订单无需支付或已支付");
        }
        // 原订单号在微信侧可能已关闭（ORDER_CLOSED -15012），不能复用；
        // 给订单换一个新的 outTradeNo（订单记录不变，仅更新订单号），再用新订单号签名
        String newOutTradeNo = "XB" + IdUtil.getSnowflakeNextIdStr();
        orderMapper.update(null, Wrappers.<SysPointsOrder>lambdaUpdate()
            .eq(SysPointsOrder::getOrderId, order.getOrderId())
            .set(SysPointsOrder::getOutTradeNo, newOutTradeNo));
        order.setOutTradeNo(newOutTradeNo);

        String sessionKey = resolveSessionKey(userId, wxCode);
        return buildPaymentParams(order, sessionKey);
    }

    @Override
    public String getOrderStatus(String outTradeNo) {
        SysPointsOrder order = orderMapper.selectOne(new LambdaQueryWrapper<SysPointsOrder>()
            .eq(SysPointsOrder::getOutTradeNo, outTradeNo));
        return order == null ? null : order.getStatus();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deductPoints(Long userId, int points, String title) {
        // 原子扣减：在数据权限忽略上下文中执行，避免异步子线程缺乏 SaTokenContext 导致报错
        int rows = DataPermissionHelper.ignore(() -> sysUserMapper.update(null, Wrappers.<SysUser>lambdaUpdate()
            .eq(SysUser::getUserId, userId)
            .ge(SysUser::getPoints, points)
            .setSql("points = points - " + points)));
        if (rows == 0) {
            return false;
        }
        SysUser user = DataPermissionHelper.ignore(() -> sysUserMapper.selectById(userId));
        long balance = user != null && user.getPoints() != null ? user.getPoints() : 0L;

        SysPointsLedger ledger = new SysPointsLedger();
        ledger.setLedgerId(IdUtil.getSnowflakeNextId());
        ledger.setUserId(userId);
        ledger.setType("consume");
        ledger.setPoints(-points);
        ledger.setBalance(balance);
        ledger.setTitle(title);
        ledgerMapper.insert(ledger);
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deductChatPoints(Long userId, Long totalTokens, String modelName, String conversationId) {
        if (userId == null || totalTokens == null || totalTokens <= 0) {
            return true;
        }
        // 从系统配置读取：1 积分 = ? Tokens（默认 200），不足 1 积分按 1 积分扣除
        String cfg = TenantHelper.ignore(() -> configService.selectConfigByKey("ai.chat.tokens.per.point"));
        int tokensPerPoint = StrUtil.isNotBlank(cfg) ? Integer.parseInt(cfg) : 200;
        int points = (int) Math.max(1, Math.ceil((double) totalTokens / tokensPerPoint));
        log.info("AI对话计费: cfg={}, tokensPerPoint={}, totalTokens={}, points={}", cfg, tokensPerPoint, totalTokens, points);

        // 先查询当前余额，确定实际可扣积分（余额不足时直接扣到 0，不放过任何应扣积分）
        SysUser user = DataPermissionHelper.ignore(() -> sysUserMapper.selectById(userId));
        long balance = user != null && user.getPoints() != null ? user.getPoints() : 0L;
        int actualPoints = (int) Math.min(balance, points);

        if (actualPoints <= 0) {
            log.warn("用户 [{}] 积分余额为 0，AI 对话 {} 积分 (对应 {} Tokens) 无法扣除", userId, points, totalTokens);
            return false;
        }

        // 原子扣减：余额不足时用 GREATEST 兜底直接扣到 0 积分，绝不扣成负数
        DataPermissionHelper.ignore(() -> sysUserMapper.update(null, Wrappers.<SysUser>lambdaUpdate()
            .eq(SysUser::getUserId, userId)
            .gt(SysUser::getPoints, 0)
            .setSql("points = GREATEST(points - " + points + ", 0)")));

        long afterBalance = Math.max(0L, balance - actualPoints);

        SysPointsLedger ledger = new SysPointsLedger();
        ledger.setLedgerId(IdUtil.getSnowflakeNextId());
        ledger.setUserId(userId);
        ledger.setType("consume");
        ledger.setPoints(-actualPoints);
        ledger.setBalance(afterBalance);
        ledger.setTitle("对话消耗");
        ledger.setConsumeType("chat");
        ledger.setTokens(totalTokens);
        ledger.setModelName(modelName);
        ledger.setConversationId(conversationId);
        ledgerMapper.insert(ledger);

        if (actualPoints < points) {
            log.info("用户 [{}] AI对话余额不足，扣除剩余 {} 积分并扣至 0 (应扣 {}，对应 {} Tokens)", userId, actualPoints, points, totalTokens);
        } else {
            log.info("用户 [{}] AI对话成功扣除 {} 积分 (对应 {} Tokens)", userId, points, totalTokens);
        }
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deductImagePoints(Long userId, String modelName) {
        if (userId == null) {
            return true;
        }
        // 从系统配置读取：生图 ? 积分/张（默认 50）
        String cfg = TenantHelper.ignore(() -> configService.selectConfigByKey("ai.image.points.per.image"));
        int points = StrUtil.isNotBlank(cfg) ? Integer.parseInt(cfg) : 50;

        // 原子扣减
        int rows = DataPermissionHelper.ignore(() -> sysUserMapper.update(null, Wrappers.<SysUser>lambdaUpdate()
            .eq(SysUser::getUserId, userId)
            .ge(SysUser::getPoints, points)
            .setSql("points = points - " + points)));
        if (rows == 0) {
            log.warn("用户 [{}] 积分余额不足，无法扣除 AI 生图 {} 积分", userId, points);
            return false;
        }
        SysUser user = DataPermissionHelper.ignore(() -> sysUserMapper.selectById(userId));
        long balance = user != null && user.getPoints() != null ? user.getPoints() : 0L;

        SysPointsLedger ledger = new SysPointsLedger();
        ledger.setLedgerId(IdUtil.getSnowflakeNextId());
        ledger.setUserId(userId);
        ledger.setType("consume");
        ledger.setPoints(-points);
        ledger.setBalance(balance);
        ledger.setTitle("生图消耗");
        ledger.setConsumeType("image");
        ledger.setModelName(modelName);
        ledgerMapper.insert(ledger);

        log.info("用户 [{}] AI生图成功扣除 {} 积分", userId, points);
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deductVoicePoints(Long userId, int charCount, String voiceId, String text) {
        if (userId == null || charCount <= 0) {
            return true;
        }
        // 从系统配置读取：语音合成 ? 积分/字（默认 1），积分 = 单价 × 字数，最少 1 积分
        String cfg = TenantHelper.ignore(() -> configService.selectConfigByKey("ai.voice.points.per.char"));
        int pointsPerChar = StrUtil.isNotBlank(cfg) ? Integer.parseInt(cfg) : 1;
        int points = Math.max(1, pointsPerChar * charCount);

        // 原子扣减
        int rows = DataPermissionHelper.ignore(() -> sysUserMapper.update(null, Wrappers.<SysUser>lambdaUpdate()
            .eq(SysUser::getUserId, userId)
            .ge(SysUser::getPoints, points)
            .setSql("points = points - " + points)));
        if (rows == 0) {
            log.warn("用户 [{}] 积分余额不足，无法扣除语音合成 {} 积分 ({} 字)", userId, points, charCount);
            return false;
        }
        SysUser user = DataPermissionHelper.ignore(() -> sysUserMapper.selectById(userId));
        long balance = user != null && user.getPoints() != null ? user.getPoints() : 0L;

        SysPointsLedger ledger = new SysPointsLedger();
        ledger.setLedgerId(IdUtil.getSnowflakeNextId());
        ledger.setUserId(userId);
        ledger.setType("consume");
        ledger.setPoints(-points);
        ledger.setBalance(balance);
        ledger.setTitle("语音合成消耗（" + charCount + "字）");
        ledger.setConsumeType("voice");
        ledger.setModelName(voiceId);
        ledgerMapper.insert(ledger);

        log.info("用户 [{}] 语音合成成功扣除 {} 积分 ({} 字, 音色 {})", userId, points, charCount, voiceId);
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deductVoiceClonePoints(Long userId, String speakerId) {
        if (userId == null) {
            return true;
        }
        // 从系统配置读取：声音复刻固定 ? 积分/次（默认 100）
        String cfg = TenantHelper.ignore(() -> configService.selectConfigByKey("ai.voice.clone.fixed.points"));
        int points = StrUtil.isNotBlank(cfg) ? Integer.parseInt(cfg) : 100;
        if (points <= 0) {
            return true;
        }

        // 原子扣减
        int rows = DataPermissionHelper.ignore(() -> sysUserMapper.update(null, Wrappers.<SysUser>lambdaUpdate()
            .eq(SysUser::getUserId, userId)
            .ge(SysUser::getPoints, points)
            .setSql("points = points - " + points)));
        if (rows == 0) {
            log.warn("用户 [{}] 积分余额不足，无法扣除声音复刻 {} 积分 (speakerId={})", userId, points, speakerId);
            return false;
        }
        SysUser user = DataPermissionHelper.ignore(() -> sysUserMapper.selectById(userId));
        long balance = user != null && user.getPoints() != null ? user.getPoints() : 0L;

        SysPointsLedger ledger = new SysPointsLedger();
        ledger.setLedgerId(IdUtil.getSnowflakeNextId());
        ledger.setUserId(userId);
        ledger.setType("consume");
        ledger.setPoints(-points);
        ledger.setBalance(balance);
        ledger.setTitle("声音复刻消耗");
        ledger.setConsumeType("voice_clone");
        ledger.setModelName(speakerId);
        ledgerMapper.insert(ledger);

        log.info("用户 [{}] 声音复刻成功扣除 {} 积分 (speakerId={})", userId, points, speakerId);
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void adminRecharge(Long userId, int points, String remark) {
        SysUser target = sysUserMapper.selectById(userId);
        if (target == null) {
            throw new ServiceException("用户不存在: " + userId);
        }
        // 原子增加积分
        sysUserMapper.update(null, Wrappers.<SysUser>lambdaUpdate()
            .eq(SysUser::getUserId, userId)
            .setSql("points = IFNULL(points, 0) + " + points));

        SysUser user = sysUserMapper.selectById(userId);
        long balance = user != null && user.getPoints() != null ? user.getPoints() : 0L;

        // 记录充值流水（操作人由 create_by 自动填充）
        SysPointsLedger ledger = new SysPointsLedger();
        ledger.setLedgerId(IdUtil.getSnowflakeNextId());
        ledger.setUserId(userId);
        ledger.setType("recharge");
        ledger.setPoints(points);
        ledger.setBalance(balance);
        ledger.setTitle(StrUtil.isNotBlank(remark) ? "管理员充值：" + remark : "管理员充值");
        ledgerMapper.insert(ledger);

        log.info("管理员 {} 为用户 {} 充值 {} 积分，当前余额 {}", LoginHelper.getUsername(), userId, points, balance);
    }

    /**
     * 微信支付兜底定时任务：每 5 分钟检查一次，回调才是主通道，这里只是补漏。
     * 超过 24 小时的未支付订单自动关闭；5 分钟内已查过的订单不重复查询。
     */
    @Scheduled(fixedDelay = 300_000)
    @Override
    public void checkPendingOrders() {
        // 超过 24 小时仍为 1(创建成功) 的订单直接关闭
        int closed = TenantHelper.ignore(() ->
            orderMapper.update(null, Wrappers.<SysPointsOrder>lambdaUpdate()
                .eq(SysPointsOrder::getStatus, STATUS_CREATED)
                .lt(SysPointsOrder::getCreateTime, new Date(System.currentTimeMillis() - 24 * 3600_000L))
                .set(SysPointsOrder::getStatus, STATUS_CLOSED))
        );
        if (closed > 0) {
            log.info("定时任务关闭 {} 笔超 24 小时未支付订单", closed);
        }

        // 仅查 30秒前~24小时内、且 5 分钟内未被查过的订单（updateTime 冷却，避免重复查微信）
        List<SysPointsOrder> pendingOrders = TenantHelper.ignore(() ->
            orderMapper.selectList(new LambdaQueryWrapper<SysPointsOrder>()
                .eq(SysPointsOrder::getStatus, STATUS_CREATED)
                .lt(SysPointsOrder::getCreateTime, new Date(System.currentTimeMillis() - 30_000))
                .gt(SysPointsOrder::getCreateTime, new Date(System.currentTimeMillis() - 24 * 3600_000L))
                .lt(SysPointsOrder::getUpdateTime, new Date(System.currentTimeMillis() - 5 * 60_000L)))
        );
        if (pendingOrders == null || pendingOrders.isEmpty()) {
            return;
        }
        log.info("定时检查 PENDING 订单，共 {} 笔", pendingOrders.size());
        for (SysPointsOrder order : pendingOrders) {
            try {
                String transactionId = queryWxOrder(order);
                if (transactionId != null) {
                    log.info("微信查询订单 {} 已支付，补入账", order.getOutTradeNo());
                    handleDeliverNotify(order.getOutTradeNo(), transactionId);
                } else {
                    // 未支付或查询失败，touch updateTime 触发冷却，避免短时间内重复查微信
                    TenantHelper.ignore(() -> orderMapper.update(null, Wrappers.<SysPointsOrder>lambdaUpdate()
                        .eq(SysPointsOrder::getOrderId, order.getOrderId())
                        .set(SysPointsOrder::getUpdateTime, new Date())));
                }
            } catch (Exception e) {
                log.error("检查订单 {} 异常", order.getOutTradeNo(), e);
            }
        }
    }

    /**
     * 调用微信 query_order 接口查询订单支付状态。
     * 已支付（status=2 已支付待发货）返回微信支付单号，未支付或查询失败返回 null。
     */
    private String queryWxOrder(SysPointsOrder order) {
        // 定时任务无登录态，需忽略租户和数据权限
        SysUser user = TenantHelper.ignore(() -> DataPermissionHelper.ignore(() ->
            sysUserMapper.selectById(order.getUserId())));
        if (user == null || StrUtil.isBlank(user.getOpenId())) {
            log.warn("订单 {} 用户 {} 无 openid，无法查询微信订单", order.getOutTradeNo(), order.getUserId());
            return null;
        }

        String accessToken = getWxAccessToken();
        if (StrUtil.isBlank(accessToken)) {
            log.warn("获取 access_token 失败，无法查询微信订单");
            return null;
        }

        // 组装请求体
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("openid", user.getOpenId());
        body.put("env", env);
        body.put("order_id", order.getOutTradeNo());
        String postBody;
        try {
            postBody = OBJECT_MAPPER.writeValueAsString(body);
        } catch (Exception e) {
            log.error("query_order 请求体序列化失败", e);
            return null;
        }

        // pay_sig = HMAC-SHA256(appKey, "/xpay/query_order" + "&" + postBody)
        String paySig = hmacSha256Hex(appKey, WX_QUERY_ORDER_URI + "&" + postBody);
        String url = String.format(WX_QUERY_ORDER_URL, accessToken, paySig);

        try {
            String resp = HttpUtil.post(url, postBody);
            JSONObject json = JSONUtil.parseObj(resp);
            int errcode = json.getInt("errcode", -1);
            if (errcode != 0) {
                log.warn("微信查询订单 {} 返回错误: {}", order.getOutTradeNo(), resp);
                return null;
            }
            JSONObject orderObj = json.getJSONObject("order");
            if (orderObj == null) {
                log.warn("微信查询订单 {} 返回无 order 对象: {}", order.getOutTradeNo(), resp);
                return null;
            }
            int status = orderObj.getInt("status", -1);
            // status: 2=已支付待发货, 3=发货中, 4=已发货，均表示已付款应入账
            if (status >= 2 && status <= 4) {
                String txId = orderObj.getStr("wxpay_order_id");
                if (StrUtil.isBlank(txId)) {
                    txId = orderObj.getStr("channel_order_id");
                }
                if (StrUtil.isBlank(txId)) {
                    txId = orderObj.getStr("wx_order_id");
                }
                return txId;
            }
            // 微信侧已退款(5)或已关闭(6)，同步更新本地订单状态，避免重复查询
            if (status >= 5) {
                String localStatus = String.valueOf(status);
                TenantHelper.ignore(() -> orderMapper.update(null, Wrappers.<SysPointsOrder>lambdaUpdate()
                    .eq(SysPointsOrder::getOutTradeNo, order.getOutTradeNo())
                    .eq(SysPointsOrder::getStatus, STATUS_CREATED)
                    .set(SysPointsOrder::getStatus, localStatus)));
                log.info("微信查询订单 {} 状态 status={}，同步关闭本地订单", order.getOutTradeNo(), status);
                return null;
            }
            log.info("微信查询订单 {} 状态 status={}，非已支付，跳过", order.getOutTradeNo(), status);
            return null;
        } catch (Exception e) {
            log.error("微信查询订单 {} 请求异常", order.getOutTradeNo(), e);
            return null;
        }
    }

    /**
     * 获取微信小程序 access_token（Redis 缓存，与 WxUserController 共享同一 key）
     */
    private String getWxAccessToken() {
        String token = RedisUtils.getCacheObject(WX_TOKEN_CACHE_KEY);
        if (StrUtil.isNotBlank(token)) {
            return token;
        }
        try {
            String url = String.format(WX_TOKEN_URL, xcxAppid, xcxSecret);
            String resp = HttpUtil.get(url);
            JSONObject json = JSONUtil.parseObj(resp);
            token = json.getStr("access_token");
            int expiresIn = json.getInt("expires_in", 7200);
            if (StrUtil.isBlank(token)) {
                log.warn("获取 access_token 失败: {}", resp);
                return null;
            }
            RedisUtils.setCacheObject(WX_TOKEN_CACHE_KEY, token, Duration.ofSeconds(expiresIn - 300));
            return token;
        } catch (Exception e) {
            log.error("获取 access_token 异常", e);
            return null;
        }
    }

    /**
     * 获取支付签名所需的 session_key：优先用前端支付前 wx.login 的新 code 实时换取（最可靠，
     * 避免登录时缓存的 session_key 过期/失效），换取失败再回退读登录时的缓存，仍为空则抛异常。
     */
    private String resolveSessionKey(Long userId, String wxCode) {
        String sessionKey = null;
        if (StrUtil.isNotBlank(wxCode)) {
            sessionKey = exchangeSessionKey(wxCode);
            if (StrUtil.isNotBlank(sessionKey)) {
                // 刷新缓存，保持缓存中始终是最新可用的 session_key
                RedisUtils.setCacheObject(SESSION_KEY_CACHE + userId, sessionKey, Duration.ofDays(3));
            }
        }
        if (StrUtil.isBlank(sessionKey)) {
            sessionKey = RedisUtils.getCacheObject(SESSION_KEY_CACHE + userId);
        }
        if (StrUtil.isBlank(sessionKey)) {
            throw new ServiceException("登录态已失效，请重新登录后再充值");
        }
        return sessionKey;
    }

    /**
     * 根据订单组装调起 wx.requestVirtualPayment 所需的签名参数。
     * signData 字段顺序固定（不能包含 platform 等多余字段），直接返回已签名的紧凑 JSON 串，
     * 前端原样透传，避免二次序列化（键序/空格差异）导致微信验签失败。
     */
    private Map<String, Object> buildPaymentParams(SysPointsOrder order, String sessionKey) {
        Map<String, Object> signData = new LinkedHashMap<>();
        signData.put("offerId", offerId);
        signData.put("buyQuantity", 1);
        signData.put("env", env);
        signData.put("currencyType", "CNY");
        signData.put("productId", order.getProductId());
        signData.put("goodsPrice", order.getAmount());
        signData.put("outTradeNo", order.getOutTradeNo());
        signData.put("attach", String.valueOf(order.getUserId()));

        String signDataJson;
        try {
            signDataJson = OBJECT_MAPPER.writeValueAsString(signData);
        } catch (Exception e) {
            log.error("signData 序列化失败", e);
            throw new ServiceException("创建支付订单失败");
        }

        // paySig = HMAC-SHA256(appKey, "requestVirtualPayment" + "&" + signDataJson)
        String paySig = hmacSha256Hex(appKey, "requestVirtualPayment" + "&" + signDataJson);
        // signature = HMAC-SHA256(sessionKey, signDataJson)，sessionKey 直接用原串，不可 base64 解码
        String signature = hmacSha256Hex(sessionKey, signDataJson);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("signData", signDataJson);
        result.put("paySig", paySig);
        result.put("signature", signature);
        result.put("mode", "short_series_goods");
        result.put("outTradeNo", order.getOutTradeNo());
        return result;
    }

    /**
     * 用 wx.login 的 code 实时换取 session_key（code2session）。
     * 失败时返回 null，由调用方回退到缓存。
     */
    private String exchangeSessionKey(String code) {
        try {
            String url = String.format(
                "https://api.weixin.qq.com/sns/jscode2session?appid=%s&secret=%s&js_code=%s&grant_type=authorization_code",
                xcxAppid, xcxSecret, code);
            String resp = HttpUtil.get(url);
            JSONObject obj = JSONUtil.parseObj(resp);
            String sessionKey = obj.getStr("session_key");
            if (StrUtil.isBlank(sessionKey)) {
                log.warn("code2session 未返回 session_key: {}", resp);
            }
            return sessionKey;
        } catch (Exception e) {
            log.error("code2session 换取 session_key 失败", e);
            return null;
        }
    }

    /**
     * HMAC-SHA256 签名，输出小写十六进制字符串
     */
    private String hmacSha256Hex(String key, String data) {
        HMac mac = new HMac(HmacAlgorithm.HmacSHA256, key.getBytes(StandardCharsets.UTF_8));
        return mac.digestHex(data);
    }
}
