/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.core;

/**
 * 模型推理接口. <br/>
 * 
 * 定义统一的模型预测方法，支持多种底层实现
 * 
 * <br/>
 * Date: 2026/06/10<br/>
 * @author liebin.zheng
 */
public interface ModelPredictor {
    
    /**
     * 执行预测
     * 
     * @param request 预测请求参数
     * @return 预测响应
     */
    PredictResponse predict(PredictRequest request);
    
    /**
     * 关闭资源
     */
    void close();
}