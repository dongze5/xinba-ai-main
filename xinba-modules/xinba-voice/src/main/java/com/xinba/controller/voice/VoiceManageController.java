package com.xinba.controller.voice;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.xinba.common.core.domain.R;
import com.xinba.common.core.validate.AddGroup;
import com.xinba.common.core.validate.EditGroup;
import com.xinba.common.idempotent.annotation.RepeatSubmit;
import com.xinba.common.log.annotation.Log;
import com.xinba.common.log.enums.BusinessType;
import com.xinba.common.mybatis.core.page.PageQuery;
import com.xinba.common.mybatis.core.page.TableDataInfo;
import com.xinba.common.web.core.BaseController;
import com.xinba.domain.bo.voice.VoicePlatformVoiceBo;
import com.xinba.domain.vo.voice.VoiceCloneTaskVo;
import com.xinba.domain.vo.voice.VoicePlatformVoiceVo;
import com.xinba.domain.vo.voice.VoiceSynthHistoryVo;
import com.xinba.service.voice.IVoiceManageService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * 声音模块 后台管理接口
 * 路由前缀 /voice/manage，供 xinba-admin-main 管理端使用
 *
 * @author xinba
 * @date 2026-07-28
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/voice/manage")
public class VoiceManageController extends BaseController {

    private final IVoiceManageService voiceManageService;

    // ==================== 平台音色 ====================

    /**
     * 平台音色分页列表
     */
    @SaCheckPermission("voice:platformVoice:list")
    @GetMapping("/platformVoice/list")
    public TableDataInfo<VoicePlatformVoiceVo> platformVoiceList(VoicePlatformVoiceBo bo, PageQuery pageQuery) {
        return voiceManageService.queryPlatformVoicePage(bo, pageQuery);
    }

    /**
     * 手动同步火山音色
     */
    @SaCheckPermission("voice:platformVoice:edit")
    @Log(title = "平台音色", businessType = BusinessType.UPDATE)
    @PostMapping("/platformVoice/sync")
    public R<Void> platformVoiceSync() {
        voiceManageService.syncPlatformVoices();
        return R.ok();
    }

    /**
     * 平台音色详情
     */
    @SaCheckPermission("voice:platformVoice:query")
    @GetMapping("/platformVoice/{id}")
    public R<VoicePlatformVoiceVo> platformVoiceInfo(@PathVariable Long id) {
        return R.ok(voiceManageService.getPlatformVoiceById(id));
    }

    /**
     * 新增平台音色
     */
    @SaCheckPermission("voice:platformVoice:add")
    @Log(title = "平台音色", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping("/platformVoice")
    public R<Void> platformVoiceAdd(@Validated(AddGroup.class) @RequestBody VoicePlatformVoiceBo bo) {
        return toAjax(voiceManageService.insertPlatformVoice(bo));
    }

    /**
     * 修改平台音色
     */
    @SaCheckPermission("voice:platformVoice:edit")
    @Log(title = "平台音色", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/platformVoice")
    public R<Void> platformVoiceEdit(@Validated(EditGroup.class) @RequestBody VoicePlatformVoiceBo bo) {
        return toAjax(voiceManageService.updatePlatformVoice(bo));
    }

    /**
     * 删除平台音色
     */
    @SaCheckPermission("voice:platformVoice:remove")
    @Log(title = "平台音色", businessType = BusinessType.DELETE)
    @DeleteMapping("/platformVoice/{ids}")
    public R<Void> platformVoiceRemove(@PathVariable Long[] ids) {
        return toAjax(voiceManageService.deletePlatformVoiceByIds(ids));
    }

    // ==================== 复刻任务 ====================

    /**
     * 声音复刻任务分页列表
     */
    @SaCheckPermission("voice:cloneTask:list")
    @GetMapping("/cloneTask/list")
    public TableDataInfo<VoiceCloneTaskVo> cloneTaskList(@RequestParam(required = false) Long userId,
                                                         @RequestParam(required = false) String status,
                                                         PageQuery pageQuery) {
        return voiceManageService.queryCloneTaskPage(userId, status, pageQuery);
    }

    /**
     * 删除复刻任务
     */
    @SaCheckPermission("voice:cloneTask:remove")
    @Log(title = "声音复刻任务", businessType = BusinessType.DELETE)
    @DeleteMapping("/cloneTask/{ids}")
    public R<Void> cloneTaskRemove(@PathVariable Long[] ids) {
        return toAjax(voiceManageService.deleteCloneTaskByIds(ids));
    }

    // ==================== 合成历史 ====================

    /**
     * 语音合成历史分页列表
     */
    @SaCheckPermission("voice:synthHistory:list")
    @GetMapping("/synthHistory/list")
    public TableDataInfo<VoiceSynthHistoryVo> synthHistoryList(@RequestParam(required = false) Long userId,
                                                               @RequestParam(required = false) String voiceType,
                                                               PageQuery pageQuery) {
        return voiceManageService.querySynthHistoryPage(userId, voiceType, pageQuery);
    }

    /**
     * 删除合成历史
     */
    @SaCheckPermission("voice:synthHistory:remove")
    @Log(title = "语音合成历史", businessType = BusinessType.DELETE)
    @DeleteMapping("/synthHistory/{ids}")
    public R<Void> synthHistoryRemove(@PathVariable Long[] ids) {
        return toAjax(voiceManageService.deleteSynthHistoryByIds(ids));
    }

}
