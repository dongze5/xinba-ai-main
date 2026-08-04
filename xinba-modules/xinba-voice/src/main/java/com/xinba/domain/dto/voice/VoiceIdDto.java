package com.xinba.domain.dto.voice;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 音色ID请求
 *
 * @author xinba
 * @date 2026-07-28
 */
@Data
public class VoiceIdDto implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "ID不能为空")
    private Long id;

}
