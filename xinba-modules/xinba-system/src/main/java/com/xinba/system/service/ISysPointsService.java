package com.xinba.system.service;

import com.xinba.common.mybatis.core.page.PageQuery;
import com.xinba.common.mybatis.core.page.TableDataInfo;
import com.xinba.system.domain.vo.SysPointsLedgerVo;
import com.xinba.system.domain.vo.SysPointsOrderVo;

import java.util.Map;

/**
 * 积分（微信虚拟支付）服务层
 *
 * @author xinba
 */
public interface ISysPointsService {

    /**
     * 小程序登录 session_key 在 Redis 中的键前缀（登录时写入，支付签名时读取）
     */
    String SESSION_KEY_CACHE = "wx:xcx:session_key:";

    /**
     * 创建积分充值订单，返回前端调起 wx.requestVirtualPayment 所需参数
     *
     * @param userId    当前登录用户ID
     * @param productId 道具ID（积分套餐标识，如 points_100）
     * @param wxCode    前端支付前 wx.login 获取的临时凭证，用于实时换取 session_key（可为空，为空时回退读缓存）
     * @return 包含 signData / paySig / signature / mode / outTradeNo 的参数集合
     */
    Map<String, Object> createOrder(Long userId, String productId, String wxCode);

    /**
     * 处理虚拟支付发货回调（xpay_goods_deliver_notify），完成积分入账。
     * 内部做了幂等处理，重复回调不会重复加分。
     *
     * @param outTradeNo    商户订单号
     * @param transactionId 微信支付单号
     */
    void handleDeliverNotify(String outTradeNo, String transactionId);

    /**
     * 查询用户积分余额
     */
    Long getBalance(Long userId);

    /**
     * 分页查询用户积分流水（按时间倒序）
     */
    TableDataInfo<SysPointsLedgerVo> getLedger(Long userId, PageQuery pageQuery);

    /**
     * 分页查询用户充值记录（按创建时间倒序）
     */
    TableDataInfo<SysPointsOrderVo> getRechargeRecords(Long userId, PageQuery pageQuery);

    /**
     * 待支付订单继续支付：原订单号在微信侧可能已关闭（ORDER_CLOSED），不能复用，
     * 因此会为订单生成新的 outTradeNo（订单记录不变，仅更新订单号），再用最新 session_key 重新签名，
     * 返回前端调起 wx.requestVirtualPayment 所需参数。
     *
     * @param userId     当前登录用户ID
     * @param outTradeNo 待支付订单当前的商户订单号（用于定位订单）
     * @param wxCode     支付前 wx.login 获取的临时凭证（可为空，为空时回退读缓存）
     * @return 包含 signData / paySig / signature / mode / outTradeNo（新订单号）的参数集合
     */
    Map<String, Object> repayOrder(Long userId, String outTradeNo, String wxCode);

    /**
     * 查询订单状态
     *
     * @return PENDING / SUCCESS / FAILED，订单不存在返回 null
     */
    String getOrderStatus(String outTradeNo);

    /**
     * 扣减积分（消费，例如 AI 聊天消耗）
     *
     * @param userId 用户ID
     * @param points 扣减积分数（正数）
     * @param title  流水标题
     * @return 余额是否充足并扣减成功
     */
    boolean deductPoints(Long userId, int points, String title);

    /**
     * 扣除 AI 对话积分（1 积分 = 200 Tokens，不足 1 积分按 1 积分扣除）
     *
     * @param userId         用户ID
     * @param totalTokens    消耗的 Total Tokens
     * @param modelName      模型名称
     * @param conversationId 会话ID
     * @return 是否扣除成功
     */
    boolean deductChatPoints(Long userId, Long totalTokens, String modelName, String conversationId);

    /**
     * 扣除 AI 生图积分（固定 50 积分 / 张）
     *
     * @param userId    用户ID
     * @param modelName 模型名称
     * @return 是否扣除成功
     */
    boolean deductImagePoints(Long userId, String modelName);

    /**
     * 扣除语音合成积分（单价从系统配置 ai.voice.points.per.char 读取，积分 = 单价 × 字数，最少 1 积分）
     *
     * @param userId    用户ID
     * @param charCount 合成文本字数
     * @param voiceId   音色标识（平台 voice_type 或复刻 speaker_id）
     * @param text      合成文本（仅用于流水标题摘要）
     * @return 是否扣除成功（余额不足返回 false）
     */
    boolean deductVoicePoints(Long userId, int charCount, String voiceId, String text);

    /**
     * 扣除声音复刻积分（固定积分，从系统配置 ai.voice.clone.fixed.points 读取，默认 100）
     *
     * @param userId    用户ID
     * @param speakerId 复刻音色 speaker_id
     * @return 是否扣除成功（余额不足返回 false）
     */
    boolean deductVoiceClonePoints(Long userId, String speakerId);

    /**
     * 管理员手动为用户充值积分（不走支付，直接入账并记录充值流水）。
     * 操作人由 MyBatis-Plus 自动填充到流水的 create_by 字段。
     *
     * @param userId 目标用户ID
     * @param points 充值积分数（正数）
     * @param remark 备注（可选，会拼接到流水标题）
     */
    void adminRecharge(Long userId, int points, String remark);

    /**
     * 定时检查 PENDING 订单：主动调用微信「查询订单」接口，确认已支付的订单自动入账。
     * 作为回调的兜底机制，防止回调丢失或处理异常导致订单永远停留在 PENDING。
     */
    void checkPendingOrders();
}
