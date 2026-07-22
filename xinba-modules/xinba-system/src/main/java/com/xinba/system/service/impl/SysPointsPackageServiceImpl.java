package com.xinba.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.xinba.common.core.constant.SystemConstants;
import com.xinba.common.core.utils.MapstructUtils;
import com.xinba.common.core.utils.StringUtils;
import com.xinba.common.mybatis.core.page.PageQuery;
import com.xinba.common.mybatis.core.page.TableDataInfo;
import com.xinba.system.domain.SysPointsPackage;
import com.xinba.system.domain.bo.SysPointsPackageBo;
import com.xinba.system.domain.vo.SysPointsPackageVo;
import com.xinba.system.mapper.SysPointsPackageMapper;
import com.xinba.system.service.ISysPointsPackageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

/**
 * 积分套餐 服务层实现
 *
 * @author xinba
 */
@RequiredArgsConstructor
@Service
public class SysPointsPackageServiceImpl implements ISysPointsPackageService {

    private final SysPointsPackageMapper baseMapper;

    @Override
    public TableDataInfo<SysPointsPackageVo> selectPagePointsPackageList(SysPointsPackageBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<SysPointsPackage> lqw = buildQueryWrapper(bo);
        Page<SysPointsPackageVo> page = baseMapper.selectVoPage(pageQuery.build(), lqw);
        return TableDataInfo.build(page);
    }

    @Override
    public SysPointsPackageVo selectPointsPackageById(Long packageId) {
        return baseMapper.selectVoById(packageId);
    }

    @Override
    public List<SysPointsPackageVo> selectPointsPackageList(SysPointsPackageBo bo) {
        LambdaQueryWrapper<SysPointsPackage> lqw = buildQueryWrapper(bo);
        return baseMapper.selectVoList(lqw);
    }

    private LambdaQueryWrapper<SysPointsPackage> buildQueryWrapper(SysPointsPackageBo bo) {
        LambdaQueryWrapper<SysPointsPackage> lqw = Wrappers.lambdaQuery();
        lqw.like(StringUtils.isNotBlank(bo.getPackageName()), SysPointsPackage::getPackageName, bo.getPackageName());
        lqw.eq(StringUtils.isNotBlank(bo.getProductId()), SysPointsPackage::getProductId, bo.getProductId());
        lqw.eq(StringUtils.isNotBlank(bo.getStatus()), SysPointsPackage::getStatus, bo.getStatus());
        lqw.orderByAsc(SysPointsPackage::getSort);
        return lqw;
    }

    @Override
    public int insertPointsPackage(SysPointsPackageBo bo) {
        SysPointsPackage entity = MapstructUtils.convert(bo, SysPointsPackage.class);
        return baseMapper.insert(entity);
    }

    @Override
    public int updatePointsPackage(SysPointsPackageBo bo) {
        SysPointsPackage entity = MapstructUtils.convert(bo, SysPointsPackage.class);
        return baseMapper.updateById(entity);
    }

    @Override
    public int deletePointsPackageByIds(Long[] packageIds) {
        return baseMapper.deleteByIds(Arrays.asList(packageIds));
    }

    @Override
    public SysPointsPackageVo selectEnabledByProductId(String productId) {
        return baseMapper.selectVoOne(new LambdaQueryWrapper<SysPointsPackage>()
            .eq(SysPointsPackage::getProductId, productId)
            .eq(SysPointsPackage::getStatus, SystemConstants.NORMAL));
    }
}
