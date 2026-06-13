/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.core;

import cn.tsquant.invest.util.kronos.config.KronosConfig;
import lombok.Builder;
import lombok.Data;

/**
 * 模型配置类. <br/>
 * 
 * 定义模型的标识和参数
 * 
 * <br/>
 * Date: 2026/06/11<br/>
 * @author liebin.zheng
 */
@Data
@Builder
public class ModelConfig {
    
    /** 分词器类型: 2k / base */
    private String tokenizer;
    
    /** 模型类型: mini / small / base */
    private String model;
    
    /** 运行设备（固定为 auto） */
    @Builder.Default
    private String device = "auto";
    
    /**
     * 获取模型唯一标识
     */
    public String getKey() {
        return tokenizer + "_" + model;
    }
    
    /**
     * 获取分词器完整名称
     */
    public String getTokenizerFullName() {
        return "NeoQuasar/Kronos-Tokenizer-" + ("2k".equals(tokenizer) ? "2k" : "base");
    }
    
    /**
     * 获取模型完整名称
     */
    public String getModelFullName() {
        return "NeoQuasar/Kronos-" + model;
    }
    
    /**
     * 获取上下文长度
     */
    public int getMaxContext() {
        return "2k".equals(tokenizer) ? 2048 : 512;
    }
    
    /**
     * 获取 ONNX 模型文件路径
     */
    public String getOnnxModelPath() {
        return String.format("%s/kronos_%s_%s.onnx", KronosConfig.MODEL_DIR, tokenizer, model);
    }
    
    /**
     * 获取 DJL 模型文件路径
     */
    public String getDjlModelPath() {
        return String.format("%s/kronos_%s_%s.pt", KronosConfig.MODEL_DIR, tokenizer, model);
    }
    
    /**
     * 默认模型配置
     */
    public static ModelConfig defaultConfig() {
        return ModelConfig.builder()
                .tokenizer("2k")
                .model("mini")
                .device("auto")
                .build();
    }
}