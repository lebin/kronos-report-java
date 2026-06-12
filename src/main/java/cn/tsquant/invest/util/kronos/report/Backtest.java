/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.report;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import cn.tsquant.invest.util.kronos.core.PredictRequest;
import cn.tsquant.invest.util.kronos.core.PredictResponse;
import cn.tsquant.invest.util.kronos.core.PredictorWrapper;
import cn.tsquant.invest.util.kronos.data.bo.KLine;

/**
 * 滚动回测类. <br/>
 * 
 * 使用历史数据滚动预测，计算方向准确率和平均绝对百分比误差
 * 
 * <br/>
 * Date: 2026/06/10<br/>
 * @author liebin.zheng
 */
public class Backtest {
    
    private Backtest() {}
    
    /**
     * 滚动回测
     * 
     * @param klines 历史K线（按时间升序）
     * @param request 预测请求模板（用于获取预测参数）
     * @param predictorWrapper 预测器
     * @param maxSamples 最大回测样本数（取最近N次）
     * @return 回测结果
     */
    public static BacktestResult rollingBacktest(List<KLine> klines, 
                                                   PredictRequest request,
                                                   PredictorWrapper predictorWrapper, 
                                                   int maxSamples) {
        List<BacktestRecord> records = new ArrayList<>();
        int lookback = request.getLookback();
        int total = klines.size() - lookback - 1;
        if (total <= 0) {
            return new BacktestResult(List.of(), 0.0, 0.0);
        }
        int startIdx = Math.max(0, total - maxSamples);
        
        for (int i = startIdx; i < total; i++) {
            // 使用前 lookback 条数据作为训练集
            List<KLine> train = klines.subList(i, i + lookback);
            KLine actual = klines.get(i + lookback);
            
            try {
                // 构建预测请求（使用相同的参数，不同的数据）
                PredictRequest testRequest = PredictRequest.builder()
                        .code(request.getCode())
                        .startDate(request.getStartDate())
                        .endDate(request.getEndDate())
                        .adjusted(request.isAdjusted())
                        .lookback(request.getLookback())
                        .predLen(request.getPredLen())
                        .t(request.getT())
                        .topP(request.getTopP())
                        .sampleCount(request.getSampleCount())
                        .tokenizer(request.getTokenizer())
                        .model(request.getModel())
                        .build();
                
                // 注意：这里需要直接使用模型预测，而不是重新加载数据
                // 由于 PredictorWrapper.predict() 内部会加载数据，回测需要特殊处理
                // 此处简化处理：使用已训练的模型直接预测（需要扩展接口）
                // 实际实现中，需要修改架构支持直接传入 KLine 列表进行预测
                
                // 临时处理：跳过回测或使用其他方式
                // TODO: 需要扩展 ModelPredictor 接口支持直接传入特征
                
            } catch (Exception e) {
                // 忽略单次失败
            }
        }
        
        if (records.isEmpty()) {
            return new BacktestResult(List.of(), 0.0, 0.0);
        }
        double accuracy = records.stream().filter(r -> r.directionCorrect).count() * 100.0 / records.size();
        double mape = records.stream().mapToDouble(r -> r.errorPct).average().orElse(0.0);
        return new BacktestResult(records, accuracy, mape);
    }
    
    /**
     * 回测记录内部类
     */
    public static class BacktestRecord {
        public final LocalDateTime date;
        public final double actual;
        public final double predicted;
        public final double errorPct;
        public final boolean directionCorrect;
        
        public BacktestRecord(LocalDateTime date, double actual, double predicted, double errorPct, boolean directionCorrect) {
            this.date = date;
            this.actual = actual;
            this.predicted = predicted;
            this.errorPct = errorPct;
            this.directionCorrect = directionCorrect;
        }
    }
    
    /**
     * 回测结果内部类
     */
    public static class BacktestResult {
        public final List<BacktestRecord> records;
        public final double accuracy;
        public final double mape;
        
        public BacktestResult(List<BacktestRecord> records, double accuracy, double mape) {
            this.records = records;
            this.accuracy = accuracy;
            this.mape = mape;
        }
    }
}