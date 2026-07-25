package com.xinba.service.chat;

import com.xinba.domain.bo.chat.ChatWorkCollectBo;
import com.xinba.domain.vo.chat.ChatWorkCollectVo;

import java.util.List;

/**
 * 作品收藏 Service 接口
 *
 * @author xinba
 */
public interface IChatWorkCollectService {

    /**
     * 收藏（幂等：已收藏直接返回）
     */
    Boolean collect(ChatWorkCollectBo bo);

    /**
     * 取消收藏
     */
    Boolean cancel(ChatWorkCollectBo bo);

    /**
     * 我的收藏列表（按 work_type 补全作品信息）
     */
    List<ChatWorkCollectVo> listMine();

    /**
     * 检查某作品是否已收藏
     */
    Boolean check(String workId, String workType);
}
