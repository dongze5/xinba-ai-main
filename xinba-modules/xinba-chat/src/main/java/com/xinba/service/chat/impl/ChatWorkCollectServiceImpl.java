package com.xinba.service.chat.impl;

import com.xinba.common.satoken.utils.LoginHelper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.xinba.domain.bo.chat.ChatWorkCollectBo;
import com.xinba.domain.entity.chat.ChatWorkCollect;
import com.xinba.mapper.chat.ChatWorkCollectMapper;
import com.xinba.service.chat.IChatWorkCollectService;
import com.xinba.service.chat.IChatHotWorkService;
import com.xinba.domain.vo.chat.ChatWorkCollectVo;
import com.xinba.domain.vo.chat.ChatHotWorkVo;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 作品收藏 Service 业务层
 *
 * @author xinba
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class ChatWorkCollectServiceImpl implements IChatWorkCollectService {

    private final ChatWorkCollectMapper baseMapper;
    private final IChatHotWorkService chatHotWorkService;

    @Override
    public Boolean collect(ChatWorkCollectBo bo) {
        Long userId = LoginHelper.getUserId();
        // 幂等：已收藏则直接返回
        LambdaQueryWrapper<ChatWorkCollect> exist = Wrappers.lambdaQuery();
        exist.eq(ChatWorkCollect::getUserId, userId)
            .eq(ChatWorkCollect::getWorkId, bo.getWorkId())
            .eq(ChatWorkCollect::getWorkType, bo.getWorkType())
            .eq(ChatWorkCollect::getDelFlag, "0");
        if (baseMapper.selectCount(exist) > 0) {
            return true;
        }
        ChatWorkCollect entity = new ChatWorkCollect();
        entity.setUserId(userId);
        entity.setWorkId(bo.getWorkId());
        entity.setWorkType(bo.getWorkType());
        return baseMapper.insert(entity) > 0;
    }

    @Override
    public Boolean cancel(ChatWorkCollectBo bo) {
        Long userId = LoginHelper.getUserId();
        LambdaQueryWrapper<ChatWorkCollect> lqw = Wrappers.lambdaQuery();
        lqw.eq(ChatWorkCollect::getUserId, userId)
            .eq(ChatWorkCollect::getWorkId, bo.getWorkId())
            .eq(ChatWorkCollect::getWorkType, bo.getWorkType());
        // 依赖 Mybatis-Plus 全局 @TableLogic 逻辑删除（del_flag）
        return baseMapper.delete(lqw) > 0;
    }

    @Override
    public List<ChatWorkCollectVo> listMine() {
        Long userId = LoginHelper.getUserId();
        LambdaQueryWrapper<ChatWorkCollect> lqw = Wrappers.lambdaQuery();
        lqw.eq(ChatWorkCollect::getUserId, userId)
            .eq(ChatWorkCollect::getDelFlag, "0")
            .orderByDesc(ChatWorkCollect::getCreateTime);
        List<ChatWorkCollectVo> list = baseMapper.selectVoList(lqw);
        // 按 work_type 补全作品展示信息
        for (ChatWorkCollectVo vo : list) {
            if ("hot".equals(vo.getWorkType())) {
                try {
                    ChatHotWorkVo hw = chatHotWorkService.queryById(Long.valueOf(vo.getWorkId()));
                    if (hw != null) {
                        vo.setTitle(hw.getTitle());
                        vo.setCover(hw.getCover());
                        vo.setPrompt(hw.getPrompt());
                        vo.setRatio(hw.getRatio());
                        vo.setColor(hw.getColor());
                    }
                }
                catch (NumberFormatException e) {
                    // workId 非数字（如生成图）跳过补全
                    log.debug("收藏作品非数字 workId，跳过补全: {}", vo.getWorkId());
                }
            }
        }
        return list;
    }

    @Override
    public Boolean check(String workId, String workType) {
        Long userId = LoginHelper.getUserId();
        LambdaQueryWrapper<ChatWorkCollect> lqw = Wrappers.lambdaQuery();
        lqw.eq(ChatWorkCollect::getUserId, userId)
            .eq(ChatWorkCollect::getWorkId, workId)
            .eq(ChatWorkCollect::getWorkType, workType)
            .eq(ChatWorkCollect::getDelFlag, "0");
        return baseMapper.selectCount(lqw) > 0;
    }
}
