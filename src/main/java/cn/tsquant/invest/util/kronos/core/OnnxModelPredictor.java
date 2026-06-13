/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.core;

import java.nio.FloatBuffer;
import java.nio.LongBuffer;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import cn.tsquant.invest.util.kronos.data.DataService;
import cn.tsquant.invest.util.kronos.data.bo.KLine;
import cn.tsquant.invest.util.kronos.utils.TradeCalendar;
import cn.tsquant.invest.util.kronos.utils.TradeDateUtils;

/**
 * ONNX Runtime 模型推理实现. <br/>
 * 
 * 使用 ONNX Runtime 加载 .onnx 模型文件进行推理
 * 通过 DataService 获取 K 线数据
 * 
 * <br/>
 * Date: 2026/06/10<br/>
 * @author liebin.zheng
 */
public class OnnxModelPredictor implements ModelPredictor {
    
    private static final Logger log = LoggerFactory.getLogger(OnnxModelPredictor.class);
    private OrtEnvironment environment;
    private OrtSession session;
    private final Object lock = new Object();
    private ModelConfig modelConfig;
    
    // 输入名称（与导出时一致）
    private static final String INPUT_S1_IDS = "s1_ids";
    private static final String INPUT_S2_IDS = "s2_ids";
    private static final String INPUT_STAMP = "stamp";
    private static final String INPUT_PADDING_MASK = "padding_mask";
    private static final String INPUT_USE_TEACHER_FORCING = "use_teacher_forcing";
    private static final String INPUT_S1_TARGETS = "s1_targets";
    
    // 输出名称
    private static final String OUTPUT_S1_LOGITS = "s1_logits";
    private static final String OUTPUT_S2_LOGITS = "s2_logits";
    
    // 模型参数
    private static final int STAMP_DIM = 5;
    private static final int S1_VOCAB_SIZE = 1024;
    private static final int S2_VOCAB_SIZE = 1024;
    
    public OnnxModelPredictor() {}
    
    public OnnxModelPredictor(ModelConfig config) throws OrtException {
        this.modelConfig = config;
        loadModel(config);
    }
    
    public void setModelConfig(ModelConfig config) throws OrtException {
        if (this.modelConfig != null && this.modelConfig.getKey().equals(config.getKey())) {
            return;
        }
        if (session != null) {
            close();
        }
        this.modelConfig = config;
        loadModel(config);
    }
    
    private void loadModel(ModelConfig config) throws OrtException {
        String modelPath = config.getOnnxModelPath();
        log.info("加载 ONNX 模型: {}, 路径: {}", config.getKey(), modelPath);
        
        environment = OrtEnvironment.getEnvironment();
        OrtSession.SessionOptions options = new OrtSession.SessionOptions();
        options.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.ALL_OPT);
        session = environment.createSession(modelPath, options);
        log.info("ONNX 模型加载成功");
        
        log.debug("模型输入: {}", session.getInputInfo().keySet());
        log.debug("模型输出: {}", session.getOutputInfo().keySet());
    }
    
    @Override
    public PredictResponse predict(PredictRequest request) {
        long startTime = System.currentTimeMillis();
        
        try {
            // 1. 解析日期
            DateTimeFormatter formatter = DateTimeFormatter.BASIC_ISO_DATE;
            LocalDate end = request.getEndDate() != null ? 
                    LocalDate.parse(request.getEndDate(), formatter) : LocalDate.now();
            LocalDate start = request.getStartDate() != null ? 
                    LocalDate.parse(request.getStartDate(), formatter) : end.minusDays(400);
            
            // 2. 通过 DataService 获取 K 线数据
            List<KLine> klines = DataService.getInstance().getKlines(
                    request.getCode(), start, end, request.isAdjusted());
            
            if (klines.isEmpty()) {
                throw new RuntimeException("未找到数据，代码: " + request.getCode());
            }
            
            log.debug("加载 {} 条K线数据", klines.size());
            
            // 3. 特征提取
            int lookback = Math.min(request.getLookback(), klines.size());
            int batchSize = 1;
            int seqLen = lookback;
            
            long[] s1Ids = extractS1Ids(klines, lookback);
            long[] s2Ids = extractS2Ids(klines, lookback);
            float[] stamp = extractStamp(klines, lookback);
            long[] paddingMask = createPaddingMask(seqLen);
            long useTeacherForcing = 0;
            long[] s1Targets = new long[seqLen];
            
            // 4. 转换为 Buffer
            LongBuffer s1IdsBuffer = LongBuffer.wrap(s1Ids);
            LongBuffer s2IdsBuffer = LongBuffer.wrap(s2Ids);
            FloatBuffer stampBuffer = FloatBuffer.wrap(stamp);
            LongBuffer paddingMaskBuffer = LongBuffer.wrap(paddingMask);
            LongBuffer useTeacherForcingBuffer = LongBuffer.wrap(new long[]{useTeacherForcing});
            LongBuffer s1TargetsBuffer = LongBuffer.wrap(s1Targets);
            
            // 5. 构建输入并推理
            Map<String, OnnxTensor> inputs = new HashMap<>();
            
            try (OnnxTensor s1IdsTensor = OnnxTensor.createTensor(environment, s1IdsBuffer, new long[]{batchSize, seqLen});
                 OnnxTensor s2IdsTensor = OnnxTensor.createTensor(environment, s2IdsBuffer, new long[]{batchSize, seqLen});
                 OnnxTensor stampTensor = OnnxTensor.createTensor(environment, stampBuffer, new long[]{batchSize, seqLen, STAMP_DIM});
                 OnnxTensor paddingMaskTensor = OnnxTensor.createTensor(environment, paddingMaskBuffer, new long[]{batchSize, seqLen});
                 OnnxTensor useTeacherForcingTensor = OnnxTensor.createTensor(environment, useTeacherForcingBuffer, new long[]{1});
                 OnnxTensor s1TargetsTensor = OnnxTensor.createTensor(environment, s1TargetsBuffer, new long[]{batchSize, seqLen})) {
                
                inputs.put(INPUT_S1_IDS, s1IdsTensor);
                inputs.put(INPUT_S2_IDS, s2IdsTensor);
                inputs.put(INPUT_STAMP, stampTensor);
                inputs.put(INPUT_PADDING_MASK, paddingMaskTensor);
                inputs.put(INPUT_USE_TEACHER_FORCING, useTeacherForcingTensor);
                inputs.put(INPUT_S1_TARGETS, s1TargetsTensor);
                
                long inferenceStart = System.currentTimeMillis();
                OrtSession.Result result;
                synchronized (lock) {
                    result = session.run(inputs);
                }
                long inferenceTime = System.currentTimeMillis() - inferenceStart;
                log.debug("ONNX 推理耗时: {} ms", inferenceTime);
                
                // 6. 解析输出
                float[][] s1Logits = extractOutput(result, OUTPUT_S1_LOGITS);
                float[][] s2Logits = extractOutput(result, OUTPUT_S2_LOGITS);
                
                result.close();
                
                long totalTime = System.currentTimeMillis() - startTime;
                log.debug("总耗时: {} ms", totalTime);
                
                // 7. 构建响应
                return buildResponse(klines, s1Logits, s2Logits, request);
            }
            
        } catch (Exception e) {
            log.error("ONNX 推理失败", e);
            throw new RuntimeException("ONNX 推理失败: " + e.getMessage(), e);
        }
    }
    
    /**
     * 提取 s1_ids（简化版，实际需要从 Tokenizer 获取）
     */
    private long[] extractS1Ids(List<KLine> klines, int lookback) {
        List<KLine> inputKlines = klines.subList(klines.size() - lookback, klines.size());
        long[] ids = new long[lookback];
        
        double lastPrice = inputKlines.get(0).close;
        for (int i = 0; i < lookback; i++) {
            KLine k = inputKlines.get(i);
            double changePct = (k.close - lastPrice) / lastPrice * 100;
            int token = (int) ((changePct + 10) / 20 * (S1_VOCAB_SIZE - 1));
            token = Math.max(0, Math.min(S1_VOCAB_SIZE - 1, token));
            ids[i] = token;
            lastPrice = k.close;
        }
        return ids;
    }
    
    /**
     * 提取 s2_ids（简化版，实际需要从 Tokenizer 获取）
     */
    private long[] extractS2Ids(List<KLine> klines, int lookback) {
        List<KLine> inputKlines = klines.subList(klines.size() - lookback, klines.size());
        long[] ids = new long[lookback];
        
        double lastVolume = inputKlines.get(0).volume;
        for (int i = 0; i < lookback; i++) {
            KLine k = inputKlines.get(i);
            double changePct = (k.volume - lastVolume) / (lastVolume + 1) * 100;
            int token = (int) ((changePct + 10) / 20 * (S2_VOCAB_SIZE - 1));
            token = Math.max(0, Math.min(S2_VOCAB_SIZE - 1, token));
            ids[i] = token;
            lastVolume = k.volume;
        }
        return ids;
    }
    
    /**
     * 提取时间戳特征
     */
    private float[] extractStamp(List<KLine> klines, int lookback) {
        List<KLine> inputKlines = klines.subList(klines.size() - lookback, klines.size());
        float[] stamp = new float[lookback * STAMP_DIM];
        
        for (int i = 0; i < lookback; i++) {
            KLine k = inputKlines.get(i);
            LocalDateTime dt = k.dateTime;
            
            stamp[i * STAMP_DIM + 0] = dt.getMinute() / 60.0f;
            stamp[i * STAMP_DIM + 1] = dt.getHour() / 24.0f;
            stamp[i * STAMP_DIM + 2] = (dt.getDayOfWeek().getValue() - 1) / 7.0f;
            stamp[i * STAMP_DIM + 3] = (dt.getDayOfMonth() - 1) / 31.0f;
            stamp[i * STAMP_DIM + 4] = (dt.getMonthValue() - 1) / 12.0f;
        }
        return stamp;
    }
    
    /**
     * 创建 padding mask（全1表示所有位置有效）
     */
    private long[] createPaddingMask(int seqLen) {
        long[] mask = new long[seqLen];
        for (int i = 0; i < seqLen; i++) {
            mask[i] = 1;
        }
        return mask;
    }
    
    /**
     * 提取输出张量
     */
    private float[][] extractOutput(OrtSession.Result result, String outputName) throws OrtException {
        OnnxTensor tensor = (OnnxTensor) result.get(outputName).orElseThrow(
            () -> new RuntimeException("未找到输出: " + outputName));
        
        long[] shape = tensor.getInfo().getShape();
        if (shape.length != 3) {
            throw new RuntimeException("期望3维输出，实际: " + shape.length);
        }
        
        int seqLen = (int) shape[1];
        int vocabSize = (int) shape[2];
        
        float[] flatData = (float[]) tensor.getValue();
        float[][] output = new float[seqLen][vocabSize];
        
        for (int i = 0; i < seqLen; i++) {
            System.arraycopy(flatData, i * vocabSize, output[i], 0, vocabSize);
        }
        
        return output;
    }
    
    /**
     * 从 logits 解码预测值
     */
    private float[] decodeFromLogits(float[][] logits) {
        int seqLen = logits.length;
        float[] result = new float[seqLen];
        
        for (int i = 0; i < seqLen; i++) {
            int maxIdx = 0;
            float maxVal = logits[i][0];
            for (int j = 1; j < logits[i].length; j++) {
                if (logits[i][j] > maxVal) {
                    maxVal = logits[i][j];
                    maxIdx = j;
                }
            }
            result[i] = (maxIdx / (float) (S1_VOCAB_SIZE - 1)) * 40 - 20;
        }
        return result;
    }
    
    /**
     * 构建预测响应
     */
    private PredictResponse buildResponse(List<KLine> klines, float[][] s1Logits, float[][] s2Logits, PredictRequest request) {
        // 解码预测值
        float[] s1Decoded = decodeFromLogits(s1Logits);
        
        int predLen = Math.min(request.getPredLen(), s1Decoded.length);
        double lastPrice = klines.get(klines.size() - 1).close;
        
        // 获取最近30个交易日K线
        int recentCount = Math.min(30, klines.size());
        List<KLine> recentKlines = klines.subList(klines.size() - recentCount, klines.size());
        List<PredictResponse.KLineItem> recent = new ArrayList<>();
        for (KLine k : recentKlines) {
            recent.add(PredictResponse.KLineItem.builder()
                    .d(k.dateTime.toLocalDate().toString())
                    .o(Math.round(k.open * 100) / 100.0)
                    .h(Math.round(k.high * 100) / 100.0)
                    .l(Math.round(k.low * 100) / 100.0)
                    .c(Math.round(k.close * 100) / 100.0)
                    .v((long) k.volume)
                    .a(Math.round(k.amount * 100) / 100.0)
                    .build());
        }
        
        // 解析预测K线
        List<PredictResponse.KLineItem> predicted = new ArrayList<>();
        LocalDate lastDate = klines.get(klines.size() - 1).dateTime.toLocalDate();
        double currentPrice = lastPrice;
        
        for (int i = 0; i < predLen; i++) {
            LocalDate predDate = TradeDateUtils.nextTradingDay(lastDate, i + 1);
            double changePct = s1Decoded[i];
            double predictedPrice = currentPrice * (1 + changePct / 100);
            
            // 简化版 OHLC 预测
            double high = predictedPrice * (1 + Math.abs(s1Decoded[i]) / 200);
            double low = predictedPrice * (1 - Math.abs(s1Decoded[i]) / 200);
            double open = currentPrice;
            
            predicted.add(PredictResponse.KLineItem.builder()
                    .d(predDate.toString())
                    .o(Math.round(open * 100) / 100.0)
                    .h(Math.round(high * 100) / 100.0)
                    .l(Math.round(low * 100) / 100.0)
                    .c(Math.round(predictedPrice * 100) / 100.0)
                    .v(0)
                    .a(0)
                    .build());
            
            currentPrice = predictedPrice;
        }
        
        // 构建摘要
        double lastPred = predicted.get(predicted.size() - 1).getC();
        double changePct = (lastPred - lastPrice) / lastPrice * 100;
        String trend = changePct > 2 ? "看涨 📈" : (changePct < -2 ? "看跌 📉" : "震荡 ➡️");
        double low = predicted.stream().mapToDouble(PredictResponse.KLineItem::getL).min().orElse(0);
        double high = predicted.stream().mapToDouble(PredictResponse.KLineItem::getH).max().orElse(0);
        
        PredictResponse.Summary summary = PredictResponse.Summary.builder()
                .currentPrice(Math.round(lastPrice * 100) / 100.0)
                .predictedPrice(Math.round(lastPred * 100) / 100.0)
                .changePct(Math.round(changePct * 100) / 100.0)
                .trend(trend)
                .low(Math.round(low * 100) / 100.0)
                .high(Math.round(high * 100) / 100.0)
                .build();
        
        // 获取最后交易日
        TradeCalendar calendar = TradeCalendar.getInstance();
        String lastTradeDate = calendar.getTradeDates(LocalDateTime.now()).lastTradeDate.toString();
        
        String modelName = request.getModelKey();
        
        return PredictResponse.builder()
                .code(request.getCode())
                .name(getStockName(request.getCode()))
                .timestamp(LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME))
                .lastTradeDate(lastTradeDate)
                .model(modelName)
                .lookback(request.getLookback())
                .predLen(request.getPredLen())
                .adjusted(request.isAdjusted())
                .summary(summary)
                .recent(recent)
                .predicted(predicted)
                .build();
    }
    
    private String getStockName(String code) {
        String name = DataService.getInstance().getStockName(code);
        return name != null ? name : code;
    }
    
    @Override
    public void close() {
        try {
            if (session != null) {
                session.close();
            }
            if (environment != null) {
                environment.close();
            }
        } catch (OrtException e) {
            log.error("关闭 ONNX 资源失败", e);
        }
    }
}