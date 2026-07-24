package com.xinba.common.chat.service.points;

/**
 * AI 消费积分扣除服务接口
 *
 * @author xinba
 */
public interface IPointsDeductionService {

    /**
     * 扣除 AI 对话积分（1 积分 = 200 Tokens，不足 1 积分按 1 积分扣除）
     *
     * @param userId         用户ID
     * @param totalTokens    消耗的 Total Tokens
     * @param modelName      模型名称
     * @param conversationId 会话ID
     * @return 是否扣除成功（余额不足返回 false）
     */
    boolean deductChatPoints(Long userId, Long totalTokens, String modelName, String conversationId);

    /**
     * 扣除 AI 生图积分（固定 50 积分 / 张）
     *
     * @param userId    用户ID
     * @param modelName 模型名称
     * @return 是否扣除成功（余额不足返回 false）
     */
    boolean deductImagePoints(Long userId, String modelName);
}
