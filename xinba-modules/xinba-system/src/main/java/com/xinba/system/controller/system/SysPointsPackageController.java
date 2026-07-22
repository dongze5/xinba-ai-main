package com.xinba.system.controller.system;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.xinba.common.core.domain.R;
import com.xinba.common.idempotent.annotation.RepeatSubmit;
import com.xinba.common.log.annotation.Log;
import com.xinba.common.log.enums.BusinessType;
import com.xinba.common.mybatis.core.page.PageQuery;
import com.xinba.common.mybatis.core.page.TableDataInfo;
import com.xinba.common.web.core.BaseController;
import com.xinba.system.domain.bo.SysPointsPackageBo;
import com.xinba.system.domain.vo.SysPointsPackageVo;
import com.xinba.system.service.ISysPointsPackageService;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

/**
 * 积分套餐 信息操作处理
 *
 * @author xinba
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/system/pointsPackage")
public class SysPointsPackageController extends BaseController {

    private final ISysPointsPackageService pointsPackageService;

    /**
     * 获取积分套餐列表
     */
    @SaCheckPermission("system:pointsPackage:list")
    @GetMapping("/list")
    public TableDataInfo<SysPointsPackageVo> list(SysPointsPackageBo bo, PageQuery pageQuery) {
        return pointsPackageService.selectPagePointsPackageList(bo, pageQuery);
    }

    /**
     * 根据套餐ID获取详细信息
     *
     * @param packageId 套餐ID
     */
    @SaCheckPermission("system:pointsPackage:query")
    @GetMapping(value = "/{packageId}")
    public R<SysPointsPackageVo> getInfo(@PathVariable Long packageId) {
        return R.ok(pointsPackageService.selectPointsPackageById(packageId));
    }

    /**
     * 新增积分套餐
     */
    @SaCheckPermission("system:pointsPackage:add")
    @Log(title = "积分套餐", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<Void> add(@Validated @RequestBody SysPointsPackageBo bo) {
        return toAjax(pointsPackageService.insertPointsPackage(bo));
    }

    /**
     * 修改积分套餐
     */
    @SaCheckPermission("system:pointsPackage:edit")
    @Log(title = "积分套餐", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping
    public R<Void> edit(@Validated @RequestBody SysPointsPackageBo bo) {
        return toAjax(pointsPackageService.updatePointsPackage(bo));
    }

    /**
     * 删除积分套餐
     *
     * @param packageIds 套餐ID串
     */
    @SaCheckPermission("system:pointsPackage:remove")
    @Log(title = "积分套餐", businessType = BusinessType.DELETE)
    @DeleteMapping("/{packageIds}")
    public R<Void> remove(@PathVariable Long[] packageIds) {
        return toAjax(pointsPackageService.deletePointsPackageByIds(packageIds));
    }
}
