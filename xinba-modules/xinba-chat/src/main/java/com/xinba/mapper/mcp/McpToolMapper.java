package com.xinba.mapper.mcp;

import org.apache.ibatis.annotations.Mapper;
import com.xinba.common.mybatis.core.mapper.BaseMapperPlus;
import com.xinba.domain.entity.mcp.McpTool;
import com.xinba.domain.vo.mcp.McpToolVo;

/**
 * MCP 工具信息 Mapper
 *
 * @author xinba team
 */
@Mapper
public interface McpToolMapper extends BaseMapperPlus<McpTool, McpToolVo> {
}
