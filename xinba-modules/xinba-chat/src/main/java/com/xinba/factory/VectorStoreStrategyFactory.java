package com.xinba.factory;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import com.xinba.config.VectorStoreProperties;
import com.xinba.service.vector.VectorStoreService;
import com.xinba.service.vector.impl.MilvusVectorStoreStrategy;
import com.xinba.service.vector.impl.QdrantVectorStoreStrategy;
import com.xinba.service.vector.impl.WeaviateVectorStoreStrategy;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * 向量库策略工厂
 * 根据配置动态选择向量库实现
 *
 * @author Yzm
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class VectorStoreStrategyFactory {

    private final VectorStoreProperties vectorStoreProperties;
    private final WeaviateVectorStoreStrategy weaviateStrategy;
    private final MilvusVectorStoreStrategy milvusStrategy;
    private final QdrantVectorStoreStrategy qdrantStrategy;

    private Map<String, VectorStoreService> strategies;

    @PostConstruct
    public void init() {
        strategies = new HashMap<>();
        strategies.put("weaviate", weaviateStrategy);
        strategies.put("milvus", milvusStrategy);
        strategies.put("qdrant", qdrantStrategy);
        log.info("向量库策略工厂初始化完成，支持的策略: {}", strategies.keySet());
    }

    /**
     * 获取当前配置的向量库策略
     */
    public VectorStoreService getStrategy() {
        String vectorStoreType = vectorStoreProperties.getType();
        if (vectorStoreType == null || vectorStoreType.trim().isEmpty()) {
            vectorStoreType = "weaviate"; // 默认使用weaviate
        }
        VectorStoreService strategy = strategies.get(vectorStoreType.toLowerCase());
        if (strategy == null) {
            log.warn("未找到向量库策略: {}, 使用默认策略: weaviate", vectorStoreType);
            strategy = strategies.get("weaviate");
        }
        log.debug("使用向量库策略: {}", vectorStoreType);
        return strategy;
    }

}
