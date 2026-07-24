package com.xinba.service.image;

import com.xinba.common.chat.domain.vo.chat.ChatModelVo;
import com.xinba.common.chat.entity.image.ImageContext;
import com.xinba.common.chat.service.image.IImageGenerationService;
import com.xinba.common.core.utils.StringUtils;
import com.xinba.common.satoken.utils.LoginHelper;
import com.xinba.system.service.ISysPointsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;

@Slf4j
@Validated
public abstract class AbstractImageGenerationService implements IImageGenerationService {

    @Autowired
    protected ISysPointsService pointsService;

    /**
     * 根据文字生成图片
     * @param imageContext 文生图上下文对象
     * @return 生成的图片URL
     */
    @Override
    public String generateImage(ImageContext imageContext){
        // 获取模型管理视图对象
        ChatModelVo chatModelVo = imageContext.getChatModelVo();
        // 获取提示词
        String prompt = imageContext.getPrompt();
        // 获取图片尺寸大小
        String size = imageContext.getSize();
        // 获取随机数种子
        Integer seed = imageContext.getSeed();
        String imageUrl = doGenerateImage(chatModelVo, prompt, size, seed);

        // 成功生成图片后触发 50 积分扣除
        if (StringUtils.isNotEmpty(imageUrl) && pointsService != null) {
            try {
                Long userId = LoginHelper.getUserId();
                if (userId != null) {
                    String modelName = chatModelVo != null ? chatModelVo.getModelName() : null;
                    pointsService.deductImagePoints(userId, modelName);
                }
            } catch (Exception e) {
                log.error("AI生图扣除积分时发生异常: {}", e.getMessage(), e);
            }
        }
        return imageUrl;
    }

    /**
     * 执行生成图片（钩子方法 - 子类必须实现）
     *
     * @param prompt 提示词
     */
    protected abstract String doGenerateImage(ChatModelVo chatModelVo, String prompt, String size, Integer seed);

    /**
     * 构建具体厂商的 ImageModel（原生SDK 非langchain4j-dashscope版）
     * 子类必须实现此方法，返回对应厂商的模型实例
     */
    protected abstract Object buildImageModel(ChatModelVo chatModelVo);
}
