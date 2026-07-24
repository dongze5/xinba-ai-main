package com.xinba.service.chat;

import com.xinba.common.mybatis.core.page.TableDataInfo;
import com.xinba.common.mybatis.core.page.PageQuery;
import com.xinba.domain.bo.chat.ChatQuickEntryBo;
import com.xinba.domain.vo.chat.ChatQuickEntryVo;

import java.util.Collection;
import java.util.List;

/**
 * 首页快捷入口配置 Service 接口
 *
 * @author xinba
 */
public interface IChatQuickEntryService {

    /**
     * 查询首页快捷入口
     *
     * @param id 主键
     * @return 首页快捷入口
     */
    ChatQuickEntryVo queryById(Long id);

    /**
     * 分页查询首页快捷入口列表
     */
    TableDataInfo<ChatQuickEntryVo> queryPageList(ChatQuickEntryBo bo, PageQuery pageQuery);

    /**
     * 查询符合条件的列表
     */
    List<ChatQuickEntryVo> queryList(ChatQuickEntryBo bo);

    /**
     * 查询小程序启用的首页快捷入口（status='0' 或未设置 NULL，排除明确禁用的 '1'）
     */
    List<ChatQuickEntryVo> queryEnabledList();

    /**
     * 新增
     */
    Boolean insertByBo(ChatQuickEntryBo bo);

    /**
     * 修改
     */
    Boolean updateByBo(ChatQuickEntryBo bo);

    /**
     * 校验并批量删除
     */
    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}