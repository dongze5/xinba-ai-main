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
import com.xinba.domain.bo.chat.ChatHotWorkBo;
import com.xinba.domain.entity.chat.ChatHotWork;
import com.xinba.mapper.chat.ChatHotWorkMapper;
import com.xinba.service.chat.IChatHotWorkService;
import org.springframework.stereotype.Service;
import com.xinba.domain.vo.chat.ChatHotWorkVo;

import java.util.List;
import java.util.Map;
import java.util.Collection;

/**
 * 首页热门作品配置 Service 业务层
 *
 * @author xinba
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class ChatHotWorkServiceImpl implements IChatHotWorkService {

    private final ChatHotWorkMapper baseMapper;

    @Override
    public ChatHotWorkVo queryById(Long id) {
        return baseMapper.selectVoById(id);
    }

    @Override
    public TableDataInfo<ChatHotWorkVo> queryPageList(ChatHotWorkBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<ChatHotWork> lqw = buildQueryWrapper(bo);
        Page<ChatHotWorkVo> result = baseMapper.selectVoPage(pageQuery.build(), lqw);
        return TableDataInfo.build(result);
    }

    @Override
    public List<ChatHotWorkVo> queryList(ChatHotWorkBo bo) {
        LambdaQueryWrapper<ChatHotWork> lqw = buildQueryWrapper(bo);
        return baseMapper.selectVoList(lqw);
    }

    @Override
    public List<ChatHotWorkVo> queryEnabledList() {
        // 兼容三种启用状态：字典值 'Y'、旧种子错误值 '0'、未设置的 NULL；只排除明确禁用的 'N' / '1'
        LambdaQueryWrapper<ChatHotWork> lqw = Wrappers.lambdaQuery();
        lqw.and(w -> w.eq(ChatHotWork::getStatus, "Y")
            .or().eq(ChatHotWork::getStatus, "0")
            .or().isNull(ChatHotWork::getStatus));
        lqw.orderByAsc(ChatHotWork::getSort, ChatHotWork::getId);
        return baseMapper.selectVoList(lqw);
    }

    private LambdaQueryWrapper<ChatHotWork> buildQueryWrapper(ChatHotWorkBo bo) {
        Map<String, Object> params = bo.getParams();
        LambdaQueryWrapper<ChatHotWork> lqw = Wrappers.lambdaQuery();
        lqw.orderByAsc(ChatHotWork::getSort, ChatHotWork::getId);
        lqw.eq(StringUtils.isNotBlank(bo.getTitle()), ChatHotWork::getTitle, bo.getTitle());
        lqw.eq(StringUtils.isNotBlank(bo.getRatio()), ChatHotWork::getRatio, bo.getRatio());
        lqw.eq(StringUtils.isNotBlank(bo.getStatus()), ChatHotWork::getStatus, bo.getStatus());
        return lqw;
    }

    @Override
    public Boolean insertByBo(ChatHotWorkBo bo) {
        ChatHotWork add = MapstructUtils.convert(bo, ChatHotWork.class);
        validEntityBeforeSave(add);
        boolean flag = baseMapper.insert(add) > 0;
        if (flag) {
            bo.setId(add.getId());
        }
        return flag;
    }

    @Override
    public Boolean updateByBo(ChatHotWorkBo bo) {
        ChatHotWork update = MapstructUtils.convert(bo, ChatHotWork.class);
        validEntityBeforeSave(update);
        return baseMapper.updateById(update) > 0;
    }

    private void validEntityBeforeSave(ChatHotWork entity) {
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
