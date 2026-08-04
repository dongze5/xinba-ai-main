package com.xinba.service.voice;

import com.xinba.common.mybatis.core.page.PageQuery;
import com.xinba.common.mybatis.core.page.TableDataInfo;
import com.xinba.domain.bo.voice.VoicePlatformVoiceBo;
import com.xinba.domain.vo.voice.VoiceCloneTaskVo;
import com.xinba.domain.vo.voice.VoicePlatformVoiceVo;
import com.xinba.domain.vo.voice.VoiceSynthHistoryVo;

/**
 * 声音模块管理端服务（后台管理系统使用）
 *
 * @author xinba
 * @date 2026-07-28
 */
public interface IVoiceManageService {

    /**
     * 分页查询平台音色
     */
    TableDataInfo<VoicePlatformVoiceVo> queryPlatformVoicePage(VoicePlatformVoiceBo bo, PageQuery pageQuery);

    /**
     * 手动同步火山引擎平台音色
     */
    void syncPlatformVoices();

    /**
     * 根据ID查询平台音色
     */
    VoicePlatformVoiceVo getPlatformVoiceById(Long id);

    /**
     * 新增平台音色
     */
    boolean insertPlatformVoice(VoicePlatformVoiceBo bo);

    /**
     * 修改平台音色
     */
    boolean updatePlatformVoice(VoicePlatformVoiceBo bo);

    /**
     * 批量删除平台音色
     */
    boolean deletePlatformVoiceByIds(Long[] ids);

    /**
     * 分页查询声音复刻任务（可按 userId / status 过滤）
     */
    TableDataInfo<VoiceCloneTaskVo> queryCloneTaskPage(Long userId, String status, PageQuery pageQuery);

    /**
     * 批量删除复刻任务
     */
    boolean deleteCloneTaskByIds(Long[] ids);

    /**
     * 分页查询语音合成历史（可按 userId / voiceType 过滤）
     */
    TableDataInfo<VoiceSynthHistoryVo> querySynthHistoryPage(Long userId, String voiceType, PageQuery pageQuery);

    /**
     * 批量删除合成历史
     */
    boolean deleteSynthHistoryByIds(Long[] ids);

}
