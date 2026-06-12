/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.core;

/**
 * 预测包装器类. <br/>
 * 
 * 封装模型调用，对外提供统一的预测接口
 * 
 * <br/>
 * Date: 2026/06/10<br/>
 * @author liebin.zheng
 */
public class PredictorWrapper {
    
    /**
     * 执行预测
     * 
     * @param request 预测请求参数
     * @return 预测响应
     */
    public PredictResponse predict(PredictRequest request) {
        ModelPredictor modelPredictor = ModelManager.getInstance().getOrLoadModel(request);
        return modelPredictor.predict(request);
    }
}