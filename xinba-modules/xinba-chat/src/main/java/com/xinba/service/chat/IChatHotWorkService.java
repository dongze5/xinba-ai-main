package com.xinba.service.chat;

import com.xinba.common.mybatis.core.page.TableDataInfo;
import com.xinba.common.mybatis.core.page.PageQuery;
import com.xinba.domain.bo.chat.ChatHotWorkBo;
import com.xinba.domain.vo.chat.ChatHotWorkVo;

import java.util.List;
import java.util.Collection;

/**
 * 首页热门作品配置 Service 接口
 *
 * @author xinba
 */
public interface IChatHotWorkService {

    ChatHotWorkVo queryById(Long id);

    TableDataInfo<ChatHotWorkVo> queryPageList(ChatHotWorkBo bo, PageQuery pageQuery);

    List<ChatHotWorkVo> queryList(ChatHotWorkBo bo);

    List<ChatHotWorkVo> queryEnabledList();

    Boolean insertByBo(ChatHotWorkBo bo);

    Boolean updateByBo(ChatHotWorkBo bo);

    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}
