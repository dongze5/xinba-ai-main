package com.xinba.service.voice.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xinba.common.core.utils.MapstructUtils;
import com.xinba.common.mybatis.core.page.PageQuery;
import com.xinba.common.mybatis.core.page.TableDataInfo;
import com.xinba.domain.bo.voice.VoicePlatformVoiceBo;
import com.xinba.domain.entity.voice.VoiceCloneTask;
import com.xinba.domain.entity.voice.VoicePlatformVoice;
import com.xinba.domain.entity.voice.VoiceSynthHistory;
import com.xinba.domain.vo.voice.VoiceCloneTaskVo;
import com.xinba.domain.vo.voice.VoicePlatformVoiceVo;
import com.xinba.domain.vo.voice.VoiceSynthHistoryVo;
import com.xinba.mapper.voice.VoiceCloneTaskMapper;
import com.xinba.mapper.voice.VoicePlatformVoiceMapper;
import com.xinba.mapper.voice.VoiceSynthHistoryMapper;
import com.xinba.service.voice.IVoiceManageService;
import com.xinba.service.voice.IVoiceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Arrays;

/**
 * 声音模块管理端服务实现
 *
 * @author xinba
 * @date 2026-07-28
 */
@RequiredArgsConstructor
@Service
public class VoiceManageServiceImpl implements IVoiceManageService {

    private final VoicePlatformVoiceMapper platformVoiceMapper;
    private final VoiceCloneTaskMapper cloneTaskMapper;
    private final VoiceSynthHistoryMapper synthHistoryMapper;
    private final IVoiceService voiceService;

    @Override
    public TableDataInfo<VoicePlatformVoiceVo> queryPlatformVoicePage(VoicePlatformVoiceBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<VoicePlatformVoice> lqw = Wrappers.lambdaQuery();
        lqw.like(StrUtil.isNotBlank(bo.getName()), VoicePlatformVoice::getName, bo.getName());
        lqw.like(StrUtil.isNotBlank(bo.getVoiceType()), VoicePlatformVoice::getVoiceType, bo.getVoiceType());
        lqw.eq(StrUtil.isNotBlank(bo.getStatus()), VoicePlatformVoice::getStatus, bo.getStatus());
        lqw.orderByAsc(VoicePlatformVoice::getSort);
        Page<VoicePlatformVoiceVo> page = platformVoiceMapper.selectVoPage(pageQuery.build(), lqw);
        return TableDataInfo.build(page);
    }

    @Override
    public void syncPlatformVoices() {
        voiceService.syncPlatformVoices();
    }

    @Override
    public VoicePlatformVoiceVo getPlatformVoiceById(Long id) {
        return platformVoiceMapper.selectVoById(id);
    }

    @Override
    public boolean insertPlatformVoice(VoicePlatformVoiceBo bo) {
        VoicePlatformVoice entity = MapstructUtils.convert(bo, VoicePlatformVoice.class);
        // 兜底：状态/排序字段为空时填充默认值，避免前端表单 defaultValue 未生效导致落库异常
        // 平台字典 SYS_NORMAL_DISABLE: 0=正常(启用) 1=停用
        if (StrUtil.isBlank(entity.getStatus())) {
            entity.setStatus("0");
        }
        if (entity.getSort() == null) {
            entity.setSort(0L);
        }
        return platformVoiceMapper.insert(entity) > 0;
    }

    @Override
    public boolean updatePlatformVoice(VoicePlatformVoiceBo bo) {
        VoicePlatformVoice entity = MapstructUtils.convert(bo, VoicePlatformVoice.class);
        return platformVoiceMapper.updateById(entity) > 0;
    }

    @Override
    public boolean deletePlatformVoiceByIds(Long[] ids) {
        return platformVoiceMapper.deleteByIds(Arrays.asList(ids)) > 0;
    }

    @Override
    public TableDataInfo<VoiceCloneTaskVo> queryCloneTaskPage(Long userId, String status, PageQuery pageQuery) {
        LambdaQueryWrapper<VoiceCloneTask> lqw = Wrappers.lambdaQuery();
        lqw.eq(userId != null, VoiceCloneTask::getUserId, userId);
        lqw.eq(StrUtil.isNotBlank(status), VoiceCloneTask::getStatus, status);
        lqw.orderByDesc(VoiceCloneTask::getId);
        Page<VoiceCloneTaskVo> page = cloneTaskMapper.selectVoPage(pageQuery.build(), lqw);
        return TableDataInfo.build(page);
    }

    @Override
    public boolean deleteCloneTaskByIds(Long[] ids) {
        return cloneTaskMapper.deleteByIds(Arrays.asList(ids)) > 0;
    }

    @Override
    public TableDataInfo<VoiceSynthHistoryVo> querySynthHistoryPage(Long userId, String voiceType, PageQuery pageQuery) {
        LambdaQueryWrapper<VoiceSynthHistory> lqw = Wrappers.lambdaQuery();
        lqw.eq(userId != null, VoiceSynthHistory::getUserId, userId);
        lqw.eq(StrUtil.isNotBlank(voiceType), VoiceSynthHistory::getVoiceType, voiceType);
        lqw.orderByDesc(VoiceSynthHistory::getId);
        Page<VoiceSynthHistoryVo> page = synthHistoryMapper.selectVoPage(pageQuery.build(), lqw);
        return TableDataInfo.build(page);
    }

    @Override
    public boolean deleteSynthHistoryByIds(Long[] ids) {
        return synthHistoryMapper.deleteByIds(Arrays.asList(ids)) > 0;
    }

}
