/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.core;

import cn.tsquant.invest.util.kronos.config.KronosConfig;
import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * HTTP 模型推理实现. <br/>
 * 
 * 通过 HTTP 调用远程 Python 模型服务进行推理
 * 将完整的 PredictRequest 传递给 Python 服务
 * 
 * <br/>
 * Date: 2026/06/10<br/>
 * @author liebin.zheng
 */
public class HttpModelPredictor implements ModelPredictor {
    
    private static final Logger log = LoggerFactory.getLogger(HttpModelPredictor.class);
    private final HttpClient httpClient;
    private final String url;
    private ModelConfig modelConfig;
    
    public HttpModelPredictor() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(KronosConfig.HTTP_CONNECT_TIMEOUT))
                .build();
        this.url = KronosConfig.MODEL_HTTP_HOST + ":" + KronosConfig.MODEL_HTTP_PORT + KronosConfig.MODEL_HTTP_ENDPOINT;
        log.info("HTTP 模型推理服务地址: {}", url);
    }
    
    public void setModelConfig(ModelConfig config) {
        this.modelConfig = config;
    }
    
    @Override
    public PredictResponse predict(PredictRequest request) {
        try {
            // 构建请求体
            JSONObject requestBody = new JSONObject();
            requestBody.put("code", request.getCode());
            requestBody.put("start_date", request.getStartDate());
            requestBody.put("end_date", request.getEndDate());
            requestBody.put("adjusted", request.isAdjusted());
            requestBody.put("lookback", request.getLookback());
            requestBody.put("pred_len", request.getPredLen());
            requestBody.put("t", request.getT());
            requestBody.put("top_p", request.getTopP());
            requestBody.put("sample_count", request.getSampleCount());
            
            if (request.getTokenizer() != null) {
                requestBody.put("tokenizer", request.getTokenizer());
            }
            if (request.getModel() != null) {
                requestBody.put("model", request.getModel());
            }
            if (modelConfig != null) {
                requestBody.put("model_key", modelConfig.getKey());
            }
            
            String jsonBody = JSON.toJSONString(requestBody);
            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofMillis(KronosConfig.HTTP_READ_TIMEOUT))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();
            
            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new RuntimeException("HTTP 预测失败，状态码: " + response.statusCode());
            }
            
            return parseResponse(JSON.parseObject(response.body()), request);
            
        } catch (Exception e) {
            throw new RuntimeException("HTTP 模型推理失败", e);
        }
    }
    
    private PredictResponse parseResponse(JSONObject result, PredictRequest request) {
        PredictResponse.PredictResponseBuilder builder = PredictResponse.builder();
        
        builder.code(result.getString("code"));
        builder.name(result.getString("name"));
        builder.timestamp(result.getString("timestamp"));
        builder.lastTradeDate(result.getString("last_trade_date"));
        builder.model(result.getString("model"));
        builder.lookback(result.getIntValue("lookback"));
        builder.predLen(result.getIntValue("pred_len"));
        builder.adjusted(result.getBooleanValue("adjusted"));
        
        // 解析摘要
        JSONObject summaryJson = result.getJSONObject("summary");
        if (summaryJson != null) {
            PredictResponse.Summary summary = PredictResponse.Summary.builder()
                    .currentPrice(summaryJson.getDoubleValue("current_price"))
                    .predictedPrice(summaryJson.getDoubleValue("predicted_price"))
                    .changePct(summaryJson.getDoubleValue("change_pct"))
                    .trend(summaryJson.getString("trend"))
                    .low(summaryJson.getDoubleValue("low"))
                    .high(summaryJson.getDoubleValue("high"))
                    .build();
            builder.summary(summary);
        }
        
        // 解析历史K线
        JSONArray recentArray = result.getJSONArray("recent");
        if (recentArray != null) {
            List<PredictResponse.KLineItem> recent = new ArrayList<>();
            for (int i = 0; i < recentArray.size(); i++) {
                JSONObject item = recentArray.getJSONObject(i);
                recent.add(PredictResponse.KLineItem.builder()
                        .d(item.getString("d"))
                        .o(item.getDoubleValue("o"))
                        .h(item.getDoubleValue("h"))
                        .l(item.getDoubleValue("l"))
                        .c(item.getDoubleValue("c"))
                        .v(item.getLongValue("v"))
                        .a(item.getDoubleValue("a"))
                        .build());
            }
            builder.recent(recent);
        }
        
        // 解析预测K线
        JSONArray predictedArray = result.getJSONArray("predicted");
        if (predictedArray != null) {
            List<PredictResponse.KLineItem> predicted = new ArrayList<>();
            for (int i = 0; i < predictedArray.size(); i++) {
                JSONObject item = predictedArray.getJSONObject(i);
                predicted.add(PredictResponse.KLineItem.builder()
                        .d(item.getString("d"))
                        .o(item.getDoubleValue("o"))
                        .h(item.getDoubleValue("h"))
                        .l(item.getDoubleValue("l"))
                        .c(item.getDoubleValue("c"))
                        .v(item.getLongValue("v"))
                        .a(item.getDoubleValue("a"))
                        .build());
            }
            builder.predicted(predicted);
        }
        
        return builder.build();
    }
    
    @Override
    public void close() {
        // HttpClient 不需要显式关闭
    }
}