/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.core;

import cn.tsquant.invest.util.kronos.config.KronosConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 模型管理器. <br/>
 * 
 * 支持多模型并存（最多3个），模型复用
 * 
 * <br/>
 * Date: 2026/06/11<br/>
 * @author liebin.zheng
 */
public class ModelManager {
    
    private static final Logger log = LoggerFactory.getLogger(ModelManager.class);
    private static final int MAX_MODELS = 3;
    
    private static volatile ModelManager instance;
    private final Map<String, ModelInstance> models = new ConcurrentHashMap<>();
    private String activeKey;
    
    private ModelManager() {}
    
    public static ModelManager getInstance() {
        if (instance == null) {
            synchronized (ModelManager.class) {
                if (instance == null) {
                    instance = new ModelManager();
                }
            }
        }
        return instance;
    }
    
    /**
     * 获取或加载模型（根据请求中的模型参数）
     */
    public ModelPredictor getOrLoadModel(PredictRequest request) {
        String tokenizer = request.getTokenizer() != null ? request.getTokenizer() : "2k";
        String model = request.getModel() != null ? request.getModel() : "mini";
        String key = tokenizer + "_" + model;
        
        // 检查是否已存在
        if (models.containsKey(key)) {
            ModelInstance inst = models.get(key);
            inst.incrementUseCount();
            activeKey = key;
            log.debug("复用模型: {}", key);
            return inst.getPredictor();
        }
        
        // 检查数量限制
        if (models.size() >= MAX_MODELS) {
            evictOldest();
        }
        
        // 加载新模型
        log.info("加载新模型: {}", key);
        ModelConfig config = ModelConfig.builder()
                .tokenizer(tokenizer)
                .model(model)
                .device("auto")
                .build();
        
        ModelPredictor predictor = ModelPredictorFactory.createPredictor(config);
        models.put(key, new ModelInstance(config, predictor));
        activeKey = key;
        
        return predictor;
    }
    
    public ModelPredictor getActivePredictor() {
        if (activeKey == null || !models.containsKey(activeKey)) {
            PredictRequest defaultRequest = PredictRequest.builder().build();
            return getOrLoadModel(defaultRequest);
        }
        return models.get(activeKey).getPredictor();
    }
    
    public boolean switchTo(PredictRequest request) {
        String tokenizer = request.getTokenizer() != null ? request.getTokenizer() : "2k";
        String model = request.getModel() != null ? request.getModel() : "mini";
        String key = tokenizer + "_" + model;
        
        if (!models.containsKey(key)) {
            return false;
        }
        activeKey = key;
        models.get(key).incrementUseCount();
        log.info("切换到模型: {}", key);
        return true;
    }
    
    public Map<String, ModelInstance> listModels() {
        return Map.copyOf(models);
    }
    
    public void unload(String key) {
        ModelInstance inst = models.remove(key);
        if (inst != null) {
            inst.getPredictor().close();
            log.info("卸载模型: {}", key);
            if (activeKey != null && activeKey.equals(key)) {
                activeKey = models.isEmpty() ? null : models.keySet().iterator().next();
            }
        }
    }
    
    public int getModelCount() {
        return models.size();
    }
    
    public int getMaxModels() {
        return MAX_MODELS;
    }
    
    private void evictOldest() {
        String oldestKey = null;
        long oldestTime = Long.MAX_VALUE;
        
        for (Map.Entry<String, ModelInstance> entry : models.entrySet()) {
            if (entry.getKey().equals(activeKey)) {
                continue;
            }
            long loadTime = entry.getValue().getLoadTime();
            if (loadTime < oldestTime) {
                oldestTime = loadTime;
                oldestKey = entry.getKey();
            }
        }
        
        if (oldestKey != null) {
            unload(oldestKey);
            log.info("模型数量已达上限，自动移除旧模型: {}", oldestKey);
        }
    }
    
    public void reset() {
        for (ModelInstance inst : models.values()) {
            inst.getPredictor().close();
        }
        models.clear();
        activeKey = null;
        log.info("模型管理器已重置");
    }
}