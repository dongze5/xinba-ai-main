package com.xinba.common.core.domain.model;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 微信小程序登录对象
 *
 * @author Antigravity
 */
@Data
public class WxLoginBody {

    /**
     * 微信小程序登录 code
     */
    @NotBlank(message = "授权code不能为空")
    private String code;

    /**
     * 租户ID（可选）
     */
    private String tenantId;

}
