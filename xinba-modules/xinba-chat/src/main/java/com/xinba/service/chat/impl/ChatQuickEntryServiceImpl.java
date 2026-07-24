package com.xinba.service.chat.impl;

import com.xinba.common.core.utils.MapstructUtils;
import com.xinba.common.core.utils.StringUtils;
import com.xinba.common.mybatis.core.page.TableDataInfo;
import com.xinba.common.mybatis.core.page.PageQuery;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import com.xinba.domain.bo.chat.ChatQuickEntryBo;
import com.xinba.domain.entity.chat.ChatQuickEntry;
import com.xinba.mapper.chat.ChatQuickEntryMapper;
import com.xinba.service.chat.IChatQuickEntryService;
import org.springframework.stereotype.Service;
import com.xinba.domain.vo.chat.ChatQuickEntryVo;

import java.util.List;
import java.util.Map;
import java.util.Collection;

/**
 * 首页快捷入口配置 Service 业务层
 *
 * @author xinba
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class ChatQuickEntryServiceImpl implements IChatQuickEntryService {

    private final ChatQuickEntryMapper baseMapper;

    @Override
    public ChatQuickEntryVo queryById(Long id) {
        return baseMapper.selectVoById(id);
    }

    @Override
    public TableDataInfo<ChatQuickEntryVo> queryPageList(ChatQuickEntryBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<ChatQuickEntry> lqw = buildQueryWrapper(bo);
        Page<ChatQuickEntryVo> result = baseMapper.selectVoPage(pageQuery.build(), lqw);
        return TableDataInfo.build(result);
    }

    @Override
    public List<ChatQuickEntryVo> queryList(ChatQuickEntryBo bo) {
        LambdaQueryWrapper<ChatQuickEntry> lqw = buildQueryWrapper(bo);
        return baseMapper.selectVoList(lqw);
    }

    @Override
    public List<ChatQuickEntryVo> queryEnabledList() {
        // 兼容三种启用状态：字典值 'Y'、旧种子错误值 '0'、未设置的 NULL；只排除明确禁用的 'N' / '1'
        LambdaQueryWrapper<ChatQuickEntry> lqw = Wrappers.lambdaQuery();
        lqw.and(w -> w.eq(ChatQuickEntry::getStatus, "Y")
            .or().eq(ChatQuickEntry::getStatus, "0")
            .or().isNull(ChatQuickEntry::getStatus));
        lqw.orderByAsc(ChatQuickEntry::getSort, ChatQuickEntry::getId);
        return baseMapper.selectVoList(lqw);
    }

    private LambdaQueryWrapper<ChatQuickEntry> buildQueryWrapper(ChatQuickEntryBo bo) {
        Map<String, Object> params = bo.getParams();
        LambdaQueryWrapper<ChatQuickEntry> lqw = Wrappers.lambdaQuery();
        lqw.orderByAsc(ChatQuickEntry::getSort, ChatQuickEntry::getId);
        lqw.eq(StringUtils.isNotBlank(bo.getName()), ChatQuickEntry::getName, bo.getName());
        lqw.eq(StringUtils.isNotBlank(bo.getModelName()), ChatQuickEntry::getModelName, bo.getModelName());
        lqw.eq(StringUtils.isNotBlank(bo.getStatus()), ChatQuickEntry::getStatus, bo.getStatus());
        lqw.like(StringUtils.isNotBlank(bo.getDesc()), ChatQuickEntry::getDesc, bo.getDesc());
        return lqw;
    }

    @Override
    public Boolean insertByBo(ChatQuickEntryBo bo) {
        ChatQuickEntry add = MapstructUtils.convert(bo, ChatQuickEntry.class);
        validEntityBeforeSave(add);
        boolean flag = baseMapper.insert(add) > 0;
        if (flag) {
            bo.setId(add.getId());
        }
        return flag;
    }

    @Override
    public Boolean updateByBo(ChatQuickEntryBo bo) {
        ChatQuickEntry update = MapstructUtils.convert(bo, ChatQuickEntry.class);
        validEntityBeforeSave(update);
        return baseMapper.updateById(update) > 0;
    }

    private void validEntityBeforeSave(ChatQuickEntry entity) {
        //TODO 唯一约束等校验
    }

    @Override
    public Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid) {
        if (Boolean.TRUE.equals(isValid)) {
            //TODO 业务校验
        }
        return baseMapper.deleteByIds(ids) > 0;
    }
}