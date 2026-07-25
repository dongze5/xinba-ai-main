package com.xinba.controller.chat;

import java.util.List;

import lombok.RequiredArgsConstructor;
import cn.dev33.satoken.annotation.SaCheckPermission;
import com.xinba.service.chat.IChatHomeBannerService;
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
import com.xinba.domain.vo.chat.ChatHomeBannerVo;
import com.xinba.domain.bo.chat.ChatHomeBannerBo;
import com.xinba.common.mybatis.core.page.TableDataInfo;
import jakarta.validation.constraints.*;

/**
 * 首页轮播图配置（小程序首页 CTA 卡片背景轮播）
 *
 * @author xinba
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/homeBanner")
public class ChatHomeBannerController extends BaseController {

    private final IChatHomeBannerService chatHomeBannerService;

    /**
     * 查询首页轮播图列表（后台用）
     */
    @SaCheckPermission("system:homeBanner:list")
    @GetMapping("/list")
    public TableDataInfo<ChatHomeBannerVo> list(ChatHomeBannerBo bo, PageQuery pageQuery) {
        return chatHomeBannerService.queryPageList(bo, pageQuery);
    }

    /**
     * 查询启用的首页轮播图（小程序专用，无需权限校验）
     * 该路径已在 application.yml 的 security.excludes 中放行
     */
    @GetMapping("/enabledList")
    public R<List<ChatHomeBannerVo>> enabledList() {
        return R.ok(chatHomeBannerService.queryEnabledList());
    }

    /**
     * 获取首页轮播图详细信息
     */
    @SaCheckPermission("system:homeBanner:list")
    @GetMapping("/{id}")
    public R<ChatHomeBannerVo> getInfo(@NotNull(message = "主键不能为空")
                                       @PathVariable Long id) {
        return R.ok(chatHomeBannerService.queryById(id));
    }

    /**
     * 新增首页轮播图
     */
    @SaCheckPermission("system:homeBanner:add")
    @Log(title = "首页轮播", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping()
    public R<Void> add(@Validated(AddGroup.class) @RequestBody ChatHomeBannerBo bo) {
        return toAjax(chatHomeBannerService.insertByBo(bo));
    }

    /**
     * 修改首页轮播图
     */
    @SaCheckPermission("system:homeBanner:edit")
    @Log(title = "首页轮播", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody ChatHomeBannerBo bo) {
        return toAjax(chatHomeBannerService.updateByBo(bo));
    }

    /**
     * 删除首页轮播图
     */
    @SaCheckPermission("system:homeBanner:remove")
    @Log(title = "首页轮播", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空")
                          @PathVariable Long[] ids) {
        return toAjax(chatHomeBannerService.deleteWithValidByIds(List.of(ids), true));
    }
}