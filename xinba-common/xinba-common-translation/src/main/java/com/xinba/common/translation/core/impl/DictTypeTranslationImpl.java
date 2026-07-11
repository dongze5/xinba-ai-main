package com.xinba.common.translation.core.impl;

import com.xinba.common.core.service.DictService;
import com.xinba.common.core.utils.StringUtils;
import com.xinba.common.translation.annotation.TranslationType;
import com.xinba.common.translation.constant.TransConstant;
import com.xinba.common.translation.core.TranslationInterface;
import lombok.AllArgsConstructor;

/**
 * 字典翻译实现
 *
 * @author Lion Li
 */
@AllArgsConstructor
@TranslationType(type = TransConstant.DICT_TYPE_TO_LABEL)
public class DictTypeTranslationImpl implements TranslationInterface<String> {

    private final DictService dictService;

    @Override
    public String translation(Object key, String other) {
        if (key instanceof String dictValue && StringUtils.isNotBlank(other)) {
            return dictService.getDictLabel(other, dictValue);
        }
        return null;
    }
}
