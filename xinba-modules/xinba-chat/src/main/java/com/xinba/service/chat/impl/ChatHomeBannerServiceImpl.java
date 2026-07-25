package com.xinba.service.chat.impl;

import com.xinba.common.core.utils.MapstructUtils;
import com.xinba.common.mybatis.core.page.TableDataInfo;
import com.xinba.common.mybatis.core.page.PageQuery;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.xinba.domain.bo.chat.ChatHomeBannerBo;
import com.xinba.domain.entity.chat.ChatHomeBanner;
import com.xinba.mapper.chat.ChatHomeBannerMapper;
import com.xinba.service.chat.IChatHomeBannerService;
import org.springframework.stereotype.Service;
import com.xinba.domain.vo.chat.ChatHomeBannerVo;

import java.util.List;
import java.util.Collection;

/**
 * 首页轮播图配置 Service 业务层
 *
 * @author xinba
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class ChatHomeBannerServiceImpl implements IChatHomeBannerService {

    private final ChatHomeBannerMapper baseMapper;

    @Override
    public ChatHomeBannerVo queryById(Long id) {
        return baseMapper.selectVoById(id);
    }

    @Override
    public TableDataInfo<ChatHomeBannerVo> queryPageList(ChatHomeBannerBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<ChatHomeBanner> lqw = Wrappers.lambdaQuery();
        lqw.orderByAsc(ChatHomeBanner::getSort, ChatHomeBanner::getId);
        Page<ChatHomeBannerVo> result = baseMapper.selectVoPage(pageQuery.build(), lqw);
        return TableDataInfo.build(result);
    }

    @Override
    public List<ChatHomeBannerVo> queryEnabledList() {
        // 兼容三种启用状态：字典值 'Y'、旧种子错误值 '0'、未设置的 NULL；只排除明确禁用的 'N' / '1'
        LambdaQueryWrapper<ChatHomeBanner> lqw = Wrappers.lambdaQuery();
        lqw.and(w -> w.eq(ChatHomeBanner::getStatus, "Y")
            .or().eq(ChatHomeBanner::getStatus, "0")
            .or().isNull(ChatHomeBanner::getStatus));
        lqw.orderByAsc(ChatHomeBanner::getSort, ChatHomeBanner::getId);
        return baseMapper.selectVoList(lqw);
    }

    @Override
    public Boolean insertByBo(ChatHomeBannerBo bo) {
        ChatHomeBanner add = MapstructUtils.convert(bo, ChatHomeBanner.class);
        boolean flag = baseMapper.insert(add) > 0;
        if (flag) {
            bo.setId(add.getId());
        }
        return flag;
    }

    @Override
    public Boolean updateByBo(ChatHomeBannerBo bo) {
        ChatHomeBanner update = MapstructUtils.convert(bo, ChatHomeBanner.class);
        return baseMapper.updateById(update) > 0;
    }

    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        return baseMapper.deleteByIds(ids) > 0;
    }
}