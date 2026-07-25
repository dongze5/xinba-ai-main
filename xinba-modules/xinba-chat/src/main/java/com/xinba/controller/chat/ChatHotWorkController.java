package com.xinba.controller.chat;

import java.util.List;

import lombok.RequiredArgsConstructor;
import cn.dev33.satoken.annotation.SaCheckPermission;
import com.xinba.service.chat.IChatHotWorkService;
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
import com.xinba.domain.vo.chat.ChatHotWorkVo;
import com.xinba.domain.bo.chat.ChatHotWorkBo;
import com.xinba.common.mybatis.core.page.TableDataInfo;
import jakarta.validation.constraints.*;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.xinba.domain.entity.chat.ChatHotWork;

/**
 * 首页热门作品配置（小程序首页热门作品卡片）
 *
 * @author xinba
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/hotWork")
public class ChatHotWorkController extends BaseController {

    private final IChatHotWorkService chatHotWorkService;

    /**
     * 查询首页热门作品列表（后台用）
     */
    @GetMapping("/list")
    public TableDataInfo<ChatHotWorkVo> list(ChatHotWorkBo bo, PageQuery pageQuery) {
        return chatHotWorkService.queryPageList(bo, pageQuery);
    }

    /**
     * 查询启用的首页热门作品（小程序专用，无需权限校验）
     * 该路径已在 application.yml 的 security.excludes 中放行
     */
    @GetMapping("/enabledList")
    public R<List<ChatHotWorkVo>> enabledList() {
        return R.ok(chatHotWorkService.queryEnabledList());
    }

    /**
     * 获取首页热门作品详细信息
     * 注：列表接口(list)未加权限校验，详情接口对齐到 list 权限，
     * 避免「能看列表却因缺 query 权限导致编辑不回显」的权限不对称问题
     */
    @SaCheckPermission("system:hotWork:list")
    @GetMapping("/{id}")
    public R<ChatHotWorkVo> getInfo(@NotNull(message = "主键不能为空")
                                       @PathVariable Long id) {
        return R.ok(chatHotWorkService.queryById(id));
    }

    /**
     * 新增首页热门作品
     */
    @SaCheckPermission("system:hotWork:add")
    @Log(title = "首页热门作品", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody ChatHotWorkBo bo) {
        return toAjax(chatHotWorkService.insertByBo(bo));
    }

    /**
     * 修改首页热门作品
     */
    @SaCheckPermission("system:hotWork:edit")
    @Log(title = "首页热门作品", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody ChatHotWorkBo bo) {
        return toAjax(chatHotWorkService.updateByBo(bo));
    }

    /**
     * 删除首页热门作品
     */
    @SaCheckPermission("system:hotWork:remove")
    @Log(title = "首页热门作品", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空")
                          @PathVariable Long[] ids) {
        return toAjax(chatHotWorkService.deleteWithValidByIds(List.of(ids), true));
    }
}
