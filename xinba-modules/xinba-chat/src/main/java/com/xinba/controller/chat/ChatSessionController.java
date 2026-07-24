package com.xinba.controller.chat;

import java.util.List;

import lombok.RequiredArgsConstructor;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.*;
import cn.dev33.satoken.annotation.SaCheckPermission;
import com.xinba.common.satoken.utils.LoginHelper;
import com.xinba.service.chat.IChatSessionService;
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
import com.xinba.common.excel.utils.ExcelUtil;
import com.xinba.domain.vo.chat.ChatSessionVo;
import com.xinba.domain.bo.chat.ChatSessionBo;
import com.xinba.common.mybatis.core.page.TableDataInfo;

/**
 * 会话管理
 *
 * @author ageerle
 * @date 2025-12-30
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/system/session")
public class ChatSessionController extends BaseController {

    private final IChatSessionService chatSessionService;

    /**
     * 查询会话管理列表
     */
    @GetMapping("/list")
    public TableDataInfo<ChatSessionVo> list(ChatSessionBo bo, PageQuery pageQuery) {
        if(!LoginHelper.isLogin()){
            // 如果用户没有登录,返回空会话列表
            return TableDataInfo.build();
        }
        // 普通用户限定只查自己的会话；超级管理员在后台可查全量
        if (!LoginHelper.isSuperAdmin() && bo.getUserId() == null) {
            bo.setUserId(LoginHelper.getUserId());
        }
        return chatSessionService.queryPageList(bo, pageQuery);
    }

    /**
     * 导出会话管理列表
     */
    @SaCheckPermission("system:session:export")
    @Log(title = "会话管理", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(ChatSessionBo bo, HttpServletResponse response) {
        List<ChatSessionVo> list = chatSessionService.queryList(bo);
        ExcelUtil.exportExcel(list, "会话管理", ChatSessionVo.class, response);
    }

    /**
     * 获取会话管理详细信息
     *
     * @param id 主键
     */
    @SaCheckPermission("system:session:query")
    @GetMapping("/{id}")
    public R<ChatSessionVo> getInfo(@NotNull(message = "主键不能为空")
                                     @PathVariable Long id) {
        return R.ok(chatSessionService.queryById(id));
    }

    /**
     * 新增会话管理
     */
    @Log(title = "会话管理", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping()
    public R<java.util.Map<String, Object>> add(@Validated(AddGroup.class) @RequestBody ChatSessionBo bo) {
        if (!LoginHelper.isLogin()) {
            return R.fail("用户未登录，无法创建会话");
        }
        if (com.xinba.common.core.utils.StringUtils.isBlank(bo.getSessionTitle()) 
                && com.xinba.common.core.utils.StringUtils.isNotBlank(bo.getSessionName())) {
            bo.setSessionTitle(bo.getSessionName());
        }
        bo.setUserId(LoginHelper.getUserId());
        chatSessionService.insertByBo(bo);

        java.util.Map<String, Object> result = new java.util.HashMap<>();
        result.put("id", String.valueOf(bo.getId()));
        result.put("sessionName", bo.getSessionTitle());
        return R.ok(result);
    }

    /**
     * 修改会话管理
     */
    @SaCheckPermission("system:session:edit")
    @Log(title = "会话管理", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping()
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody ChatSessionBo bo) {
        return toAjax(chatSessionService.updateByBo(bo));
    }

    /**
     * 删除会话管理
     *
     * @param ids 主键串
     */
    @Log(title = "会话管理", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public R<Void> remove(@NotEmpty(message = "主键不能为空")
                          @PathVariable Long[] ids) {
        if (!LoginHelper.isLogin()) {
            return R.fail("用户未登录，无法删除会话");
        }
        return toAjax(chatSessionService.deleteWithValidByIds(List.of(ids), true));
    }
}
