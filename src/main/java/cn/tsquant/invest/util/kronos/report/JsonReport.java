/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.report;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

import cn.tsquant.invest.util.kronos.core.PredictRequest;
import cn.tsquant.invest.util.kronos.core.PredictResponse;
import cn.tsquant.invest.util.kronos.data.bo.KLine;

/**
 * JSON报告生成类. <br/>
 * 
 * 生成纯数据格式的预测报告，不包含图表和回测
 * 
 * <br/>
 * Date: 2026/06/11<br/>
 * @author liebin.zheng
 */
public class JsonReport {
    
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    
    private JsonReport() {}
    
    /**
     * 生成JSON报告
     * 
     * @param klines 历史K线数据
     * @param response 预测响应
     * @param request 预测请求
     * @param outputPath 输出路径（可为null，不保存文件）
     * @param verbose 是否输出详细信息
     * @return JSON字符串
     */
    public static String generateJsonReport(List<KLine> klines,
                                             PredictResponse response,
                                             PredictRequest request,
                                             Path outputPath,
                                             boolean verbose) throws IOException {
        
        JSONObject root = new JSONObject();
        
        // 1. 基本信息
        root.put("code", request.getCode());
        root.put("name", response.getName());
        root.put("timestamp", LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME));
        root.put("last_trade_date", response.getLastTradeDate());
        root.put("model", response.getModel());
        root.put("lookback", request.getLookback());
        root.put("pred_len", request.getPredLen());
        root.put("adjusted", request.isAdjusted());
        
        // 2. 预测摘要
        JSONObject summary = new JSONObject();
        summary.put("current_price", response.getSummary().getCurrentPrice());
        summary.put("predicted_price", response.getSummary().getPredictedPrice());
        summary.put("change_pct", response.getSummary().getChangePct());
        summary.put("trend", response.getSummary().getTrend());
        summary.put("low", response.getSummary().getLow());
        summary.put("high", response.getSummary().getHigh());
        root.put("summary", summary);
        
        // 3. 最近30个交易日K线（字段缩写）
        JSONArray recentArray = new JSONArray();
        int recentCount = Math.min(30, klines.size());
        List<KLine> recent = klines.subList(klines.size() - recentCount, klines.size());
        for (KLine k : recent) {
            JSONObject item = new JSONObject();
            item.put("d", k.dateTime.format(DATE_FORMATTER));
            item.put("o", Math.round(k.open * 100) / 100.0);
            item.put("h", Math.round(k.high * 100) / 100.0);
            item.put("l", Math.round(k.low * 100) / 100.0);
            item.put("c", Math.round(k.close * 100) / 100.0);
            item.put("v", (long) k.volume);
            item.put("a", Math.round(k.amount * 100) / 100.0);
            recentArray.add(item);
        }
        root.put("recent", recentArray);
        
        // 4. 未来N个交易日预测K线（字段缩写）
        JSONArray predictedArray = new JSONArray();
        for (PredictResponse.KLineItem p : response.getPredicted()) {
            JSONObject item = new JSONObject();
            item.put("d", p.getD());
            item.put("o", p.getO());
            item.put("h", p.getH());
            item.put("l", p.getL());
            item.put("c", p.getC());
            item.put("v", p.getV());
            item.put("a", p.getA());
            predictedArray.add(item);
        }
        root.put("predicted", predictedArray);
        
        // 生成JSON字符串
        String json = JSON.toJSONString(root);
        
        // 保存文件
        if (outputPath != null) {
            Files.createDirectories(outputPath.getParent());
            Files.writeString(outputPath, json);
            if (verbose) {
                System.out.println("JSON报告已保存至: " + outputPath);
            }
        }
        
        return json;
    }
}