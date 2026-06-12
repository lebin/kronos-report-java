/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.core;

import lombok.Builder;
import lombok.Data;

/**
 * 预测请求类. <br/>
 * 
 * 统一的预测请求参数，包含数据参数和预测参数
 * 
 * <br/>
 * Date: 2026/06/11<br/>
 * @author liebin.zheng
 */
@Data
@Builder
public class PredictRequest {
    
    // ==================== 数据参数 ====================
    /** 股票/基金/期货/指数代码 */
    private String code;
    
    /** 开始日期 YYYYMMDD */
    private String startDate;
    
    /** 结束日期 YYYYMMDD */
    private String endDate;
    
    /** 是否前复权（默认true） */
    @Builder.Default
    private boolean adjusted = true;
    
    // ==================== 预测参数 ====================
    /** 回溯窗口长度（默认512） */
    @Builder.Default
    private int lookback = 512;
    
    /** 预测步数（默认5） */
    @Builder.Default
    private int predLen = 5;
    
    /** 温度参数（默认0.6） */
    @Builder.Default
    private double t = 0.6;
    
    /** 核采样参数（默认0.8） */
    @Builder.Default
    private double topP = 0.8;
    
    /** 采样次数（默认5） */
    @Builder.Default
    private int sampleCount = 5;
    
    // ==================== 模型参数（可选） ====================
    /** 分词器类型（可选，不指定则使用默认） */
    private String tokenizer;
    
    /** 模型类型（可选，不指定则使用默认） */
    private String model;
    
    /**
     * 获取模型标识
     */
    public String getModelKey() {
        String t = tokenizer != null ? tokenizer : "2k";
        String m = model != null ? model : "mini";
        return t + "_" + m;
    }
}