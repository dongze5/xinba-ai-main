package com.xinba.controller.voice;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.xinba.common.web.core.BaseController;
import com.xinba.common.core.domain.R;
import com.xinba.common.core.exception.ServiceException;
import com.xinba.common.satoken.utils.LoginHelper;
import com.xinba.service.voice.IVoiceService;
import com.xinba.service.voice.IVoiceCloneService;
import com.xinba.domain.vo.voice.VoiceCloneTaskVo;
import com.xinba.domain.vo.voice.VoicePlatformVoiceVo;
import com.xinba.domain.vo.voice.VoiceSynthHistoryVo;
import com.xinba.domain.dto.voice.VoiceSynthDto;
import com.xinba.domain.dto.voice.VoiceIdDto;
import com.xinba.domain.dto.voice.VoiceRenameDto;

import java.io.IOException;
import java.util.List;

/**
 * 声音模块控制器
 * 路由前缀 /voice，与小程序端 src/api/voice.ts 契约对齐
 *
 * @author xinba
 * @date 2026-07-28
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/voice")
public class VoiceController extends BaseController {

    private final IVoiceService voiceService;
    private final IVoiceCloneService voiceCloneService;

    /**
     * 平台音色列表
     */
    @GetMapping("/platformVoices")
    public R<List<VoicePlatformVoiceVo>> platformVoices() {
        return R.ok(voiceService.listPlatformVoices());
    }

    /**
     * 我的复刻音色列表
     */
    @GetMapping("/myVoices")
    public R<List<VoiceCloneTaskVo>> myVoices() {
        return R.ok(voiceService.listMyVoices(LoginHelper.getUserId()));
    }

    /**
     * 提交声音复刻训练（上传录音文件）
     */
    @PostMapping("/clone")
    public R<Long> clone(@RequestParam("name") String name,
                         @RequestParam("audio") MultipartFile audio) {
        try {
            byte[] bytes = audio.getBytes();
            String fmt = resolveFormat(audio.getOriginalFilename());
            return R.ok(voiceCloneService.submitClone(LoginHelper.getUserId(), name, bytes, fmt));
        } catch (IOException e) {
            throw new ServiceException("读取音频失败");
        }
    }

    /**
     * 查询复刻训练状态
     */
    @GetMapping("/clone/status")
    public R<VoiceCloneTaskVo> cloneStatus(@RequestParam("taskId") Long taskId) {
        return R.ok(voiceCloneService.getCloneStatus(LoginHelper.getUserId(), taskId));
    }

    /**
     * 语音合成（preview=true 为试听，不扣积分、不存历史）
     */
    @PostMapping("/synth")
    public R<String> synth(@RequestBody @Valid VoiceSynthDto dto) {
        return R.ok(voiceService.synth(LoginHelper.getUserId(), dto.getText(), dto.getVoiceId(), dto.isPreview(), dto.getPrompt(), dto.getSpeechRate()));
    }

    /**
     * 合成历史
     */
    @GetMapping("/synth/history")
    public R<List<VoiceSynthHistoryVo>> history() {
        return R.ok(voiceService.listSynthHistory(LoginHelper.getUserId()));
    }

    /**
     * 删除合成历史
     */
    @DeleteMapping("/synth/history")
    public R<Void> deleteHistory(@RequestParam("id") Long id) {
        return toAjax(voiceService.deleteSynthHistory(LoginHelper.getUserId(), id));
    }

    /**
     * 删除我的音色
     */
    @DeleteMapping("/myVoices")
    public R<Void> remove(@RequestParam("id") Long id) {
        return toAjax(voiceService.deleteVoice(LoginHelper.getUserId(), id));
    }

    /**
     * 设为默认音色
     */
    @PutMapping("/myVoices/default")
    public R<Void> setDefault(@RequestBody @Valid VoiceIdDto dto) {
        return toAjax(voiceService.setDefaultVoice(LoginHelper.getUserId(), dto.getId()));
    }

    /**
     * 重命名音色
     */
    @PutMapping("/myVoices/rename")
    public R<Void> rename(@RequestBody @Valid VoiceRenameDto dto) {
        return toAjax(voiceService.renameVoice(LoginHelper.getUserId(), dto.getId(), dto.getName()));
    }

    private String resolveFormat(String filename) {
        if (filename == null) {
            return "wav";
        }
        int idx = filename.lastIndexOf('.');
        if (idx >= 0 && idx < filename.length() - 1) {
            return filename.substring(idx + 1).toLowerCase();
        }
        return "wav";
    }

}
