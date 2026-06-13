/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.core;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import cn.tsquant.invest.util.kronos.config.KronosConfig;

/**
 * 模型推理工厂类. <br/>
 * 
 * 根据配置自动选择模型推理方式（HTTP优先，其次ONNX，最后DJL）
 * 设备固定为 auto
 * 
 * <br/>
 * Date: 2026/06/10<br/>
 * @author liebin.zheng
 */
public class ModelPredictorFactory {
    
    private static final Logger log = LoggerFactory.getLogger(ModelPredictorFactory.class);
    
    /**
     * 创建模型推理实例（不缓存，由 ModelManager 管理缓存）
     */
    public static ModelPredictor createPredictor(ModelConfig config) {
        // 优先使用 HTTP 服务
        if (KronosConfig.USE_HTTP_FIRST) {
            try {
                HttpModelPredictor predictor = new HttpModelPredictor();
                predictor.setModelConfig(config);
                log.info("使用 HTTP 模型推理服务");
                return predictor;
            } catch (Exception e) {
                log.warn("HTTP 模型服务不可用，回退到本地引擎: {}", e.getMessage());
            }
        }
        
        // 回退 ONNX
        try {
            OnnxModelPredictor predictor = new OnnxModelPredictor(config);
            log.info("使用 ONNX Runtime 进行推理");
            return predictor;
        } catch (Exception e) {
            log.warn("ONNX 初始化失败，回退到 DJL: {}", e.getMessage());
        }
        
        // 最后回退 DJL
        try {
            DjlModelPredictor predictor = new DjlModelPredictor(config);
            log.info("使用 DJL (PyTorch) 进行推理");
            return predictor;
        } catch (Exception e) {
            throw new RuntimeException("无法初始化任何模型推理引擎", e);
        }
    }
    
}