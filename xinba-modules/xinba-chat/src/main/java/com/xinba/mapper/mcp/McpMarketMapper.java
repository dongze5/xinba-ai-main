package com.xinba.mapper.mcp;

import org.apache.ibatis.annotations.Mapper;
import com.xinba.common.mybatis.core.mapper.BaseMapperPlus;
import com.xinba.domain.entity.mcp.McpMarket;
import com.xinba.domain.vo.mcp.McpMarketVo;

/**
 * MCP 市场信息 Mapper
 *
 * @author xinba team
 */
@Mapper
public interface McpMarketMapper extends BaseMapperPlus<McpMarket, McpMarketVo> {
}
