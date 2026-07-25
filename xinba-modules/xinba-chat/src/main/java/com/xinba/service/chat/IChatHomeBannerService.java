package com.xinba.service.chat;

import com.xinba.common.mybatis.core.page.TableDataInfo;
import com.xinba.common.mybatis.core.page.PageQuery;
import com.xinba.domain.bo.chat.ChatHomeBannerBo;
import com.xinba.domain.vo.chat.ChatHomeBannerVo;

import java.util.List;
import java.util.Collection;

/**
 * 首页轮播图配置 Service 接口
 *
 * @author xinba
 */
public interface IChatHomeBannerService {

    ChatHomeBannerVo queryById(Long id);

    TableDataInfo<ChatHomeBannerVo> queryPageList(ChatHomeBannerBo bo, PageQuery pageQuery);

    List<ChatHomeBannerVo> queryEnabledList();

    Boolean insertByBo(ChatHomeBannerBo bo);

    Boolean updateByBo(ChatHomeBannerBo bo);

    Boolean deleteWithValidByIds(Collection<Long> ids, Boolean isValid);
}