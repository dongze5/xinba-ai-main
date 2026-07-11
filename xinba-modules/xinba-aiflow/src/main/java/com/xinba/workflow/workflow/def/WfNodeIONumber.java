package com.xinba.workflow.workflow.def;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import com.xinba.workflow.enums.WfIODataTypeEnum;
import com.xinba.workflow.workflow.data.NodeIOData;
import com.xinba.workflow.workflow.data.NodeIODataNumberContent;

/**
 * 用户输入参数-数字类型 参数定义
 */
@EqualsAndHashCode(callSuper = true)
@Data
@NoArgsConstructor
public class WfNodeIONumber extends WfNodeIO {
    protected Integer type = WfIODataTypeEnum.NUMBER.getValue();

    @Override
    public boolean checkValue(NodeIOData data) {
        if (!(data.getContent() instanceof NodeIODataNumberContent nodeIONumber)) {
            return false;
        }
        return !required || null != nodeIONumber.getValue();
    }
}
