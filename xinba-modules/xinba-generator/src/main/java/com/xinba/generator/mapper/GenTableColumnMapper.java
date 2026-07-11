package com.xinba.generator.mapper;

import com.baomidou.mybatisplus.annotation.InterceptorIgnore;
import com.xinba.common.mybatis.core.mapper.BaseMapperPlus;
import com.xinba.generator.domain.GenTableColumn;

/**
 * 业务字段 数据层
 *
 * @author Lion Li
 */
@InterceptorIgnore(dataPermission = "true", tenantLine = "true")
public interface GenTableColumnMapper extends BaseMapperPlus<GenTableColumn, GenTableColumn> {

}
