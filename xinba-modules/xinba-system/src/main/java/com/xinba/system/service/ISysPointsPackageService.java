package com.xinba.system.service;

import com.xinba.common.mybatis.core.page.PageQuery;
import com.xinba.common.mybatis.core.page.TableDataInfo;
import com.xinba.system.domain.bo.SysPointsPackageBo;
import com.xinba.system.domain.vo.SysPointsPackageVo;

import java.util.List;

/**
 * 积分套餐 服务层
 *
 * @author xinba
 */
public interface ISysPointsPackageService {

    /**
     * 分页查询积分套餐列表
     *
     * @param bo        查询条件
     * @param pageQuery 分页参数
     * @return 积分套餐分页列表
     */
    TableDataInfo<SysPointsPackageVo> selectPagePointsPackageList(SysPointsPackageBo bo, PageQuery pageQuery);

    /**
     * 查询积分套餐详情
     *
     * @param packageId 套餐ID
     * @return 积分套餐
     */
    SysPointsPackageVo selectPointsPackageById(Long packageId);

    /**
     * 查询积分套餐列表
     *
     * @param bo 查询条件
     * @return 积分套餐集合
     */
    List<SysPointsPackageVo> selectPointsPackageList(SysPointsPackageBo bo);

    /**
     * 新增积分套餐
     *
     * @param bo 积分套餐
     * @return 结果
     */
    int insertPointsPackage(SysPointsPackageBo bo);

    /**
     * 修改积分套餐
     *
     * @param bo 积分套餐
     * @return 结果
     */
    int updatePointsPackage(SysPointsPackageBo bo);

    /**
     * 批量删除积分套餐
     *
     * @param packageIds 套餐ID数组
     * @return 结果
     */
    int deletePointsPackageByIds(Long[] packageIds);

    /**
     * 按道具ID查询启用状态的套餐（供支付下单使用）
     *
     * @param productId 道具ID
     * @return 套餐，不存在或已停用返回 null
     */
    SysPointsPackageVo selectEnabledByProductId(String productId);
}
