package com.xinba.controller.chat;

import java.util.List;

import lombok.RequiredArgsConstructor;
import cn.dev33.satoken.annotation.SaCheckPermission;
import com.xinba.service.chat.IChatQuickEntryService;
import org.springframework.web.bind.annotation.*;
import org.springframework.validation.annotation.Validated;
import com.xinba.common.idempotent.annotation.RepeatSubmit;
import com.xinba.common.log.annotation.Log;
import com.xinba.common.web.core.BaseController;
import com.xinba.common.mybatis.core.page.PageQuery;
import com.xinba.common.core.domain.R;
import com.xinba.common.core.validate.AddGroup;
import com.xinba.common.core.validate.EditGroup;
import com.xinba.common.log.enums.BusinessType;
import com.xinba.domain.vo.chat.ChatQuickEntryVo;
import com.xinba.domain.bo.chat.ChatQuickEntryBo;
import com.xinba.common.mybatis.core.page.TableDataInfo;
import jakarta.validation.constraints.*;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xinba.domain.entity.chat.ChatQuickEntry;

/**
 * 首页快捷入口配置（小程序首页 4 个卡片）
 *
 * @author xinba
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/quickEntry")
public class ChatQuickEntryController extends BaseController {

    private final IChatQuickEntryService chatQuickEntryService;

    /**
     * 查询首页快捷入口列表（后台用）
     */
    @GetMapping("/list")
    public TableDataInfo<ChatQuickEntryVo> list(ChatQuickEntryBo bo, PageQuery pageQuery) {
        return chatQuickEntryService.queryPageList(bo, pageQuery);
    }

    /**
     * 查询启用的首页快捷入口（小程序专用，无需权限校验）
     * 该路径已在 application.yml 的 security.excludes 中放行
     */
    @GetMapping("/enabledList")
    public R<List<ChatQuickEntryVo>> enabledList() {
        return R.ok(chatQuickEntryService.queryEnabledList());
    }

    /**
     * 获取首页快捷入口详细信息
     */
    @SaCheckPermission("system:quickEntry:query")
    @GetMapping("/{id}")
    public R<ChatQuickEntryVo> getInfo(@NotNull(message = "主键不能为空")
                                       @PathVariable Long id) {
        return R.ok(chatQuickEntryService.queryById(id));
    }

    /**
     * 新增首页快捷入口
     */
    @SaCheckPermission("system:quickEntry:add")
    @Log(title = "首页快捷入口", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody ChatQuickEntryBo bo) {
        return toAjax(chatQuickEntryService.insertByBo(bo));
    }

    /**
     * 修改首页快捷入口
     */
    @SaCheckPermission("system:quickEntry:edit")
    @Log(title = "首页快捷入口", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody ChatQuickEntryBo bo) {
        return toAjax(chatQuickEntryService.updateByBo(bo));
    }

    /**
     * 删除首页快捷入口
     */
    @SaCheckPermission("system:quickEntry:remove")
    @Log(title = "首页快捷入口", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空")
                          @PathVariable Long[] ids) {
        return toAjax(chatQuickEntryService.deleteWithValidByIds(List.of(ids), true));
    }
}