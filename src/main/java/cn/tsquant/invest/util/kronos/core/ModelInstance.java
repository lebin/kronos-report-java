/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.core;

import lombok.Getter;

/**
 * 模型实例. <br/>
 * 
 * 封装模型实例及其元数据
 * 
 * <br/>
 * Date: 2026/06/11<br/>
 * @author liebin.zheng
 */
@Getter
public class ModelInstance {
    
    private final ModelConfig config;
    private final ModelPredictor predictor;
    private final long loadTime;
    private int useCount;
    
    public ModelInstance(ModelConfig config, ModelPredictor predictor) {
        this.config = config;
        this.predictor = predictor;
        this.loadTime = System.currentTimeMillis();
        this.useCount = 1;
    }
    
    public void incrementUseCount() {
        this.useCount++;
    }
    
    public String getKey() {
        return config.getKey();
    }
}