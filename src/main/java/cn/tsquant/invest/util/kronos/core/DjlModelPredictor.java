/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.core;

import cn.tsquant.invest.util.kronos.data.DataService;
import cn.tsquant.invest.util.kronos.data.bo.KLine;
import cn.tsquant.invest.util.kronos.utils.TradeCalendar;
import cn.tsquant.invest.util.kronos.utils.TradeDateUtils;
import ai.djl.Model;
import ai.djl.ModelException;
import ai.djl.inference.Predictor;
import ai.djl.ndarray.NDArray;
import ai.djl.ndarray.NDList;
import ai.djl.ndarray.NDManager;
import ai.djl.ndarray.types.DataType;
import ai.djl.ndarray.types.Shape;
import ai.djl.translate.TranslateException;
import ai.djl.translate.Translator;
import ai.djl.translate.TranslatorContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * DJL PyTorch 模型推理实现. <br/>
 * 
 * 使用 Deep Java Library 加载 PyTorch 模型文件进行推理
 * 通过 DataService 获取 K 线数据
 * 
 * <br/>
 * Date: 2026/06/10<br/>
 * @author liebin.zheng
 */
public class DjlModelPredictor implements ModelPredictor {
    
    private static final Logger log = LoggerFactory.getLogger(DjlModelPredictor.class);
    private Model model;
    private Predictor<float[][], float[][]> predictor;
    private final Object lock = new Object();
    private ModelConfig modelConfig;
    
    public DjlModelPredictor() {}
    
    public DjlModelPredictor(ModelConfig config) throws IOException, ModelException {
        this.modelConfig = config;
        loadModel(config);
    }
    
    public void setModelConfig(ModelConfig config) throws IOException, ModelException {
        if (this.modelConfig != null && this.modelConfig.getKey().equals(config.getKey())) {
            return;
        }
        if (predictor != null) {
            close();
        }
        this.modelConfig = config;
        loadModel(config);
    }
    
    private void loadModel(ModelConfig config) throws IOException, ModelException {
        String modelPath = config.getDjlModelPath();
        log.info("加载 DJL 模型: {}, 路径: {}", config.getKey(), modelPath);
        
        model = Model.newInstance("kronos_" + config.getKey());
        model.load(Paths.get(modelPath));
        predictor = model.newPredictor(new FeatureTranslator());
        log.info("DJL PyTorch 模型加载成功");
    }
    
    @Override
    public PredictResponse predict(PredictRequest request) {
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
                throw new RuntimeException("未找到数据");
            }
            
            // 3. 特征提取
            int lookback = Math.min(request.getLookback(), klines.size());
            float[][] features = extractFeatures(klines, lookback);
            
            // 4. DJL 推理
            float[][] output;
            synchronized (lock) {
                output = predictor.predict(features);
            }
            
            // 5. 构建响应
            return buildResponse(klines, output, request);
            
        } catch (Exception e) {
            throw new RuntimeException("DJL 推理失败", e);
        }
    }
    
    private float[][] extractFeatures(List<KLine> klines, int lookback) {
        List<KLine> inputKlines = klines.subList(klines.size() - lookback, klines.size());
        double basePrice = inputKlines.get(inputKlines.size() - 1).close;
        float[][] features = new float[lookback][6];
        for (int i = 0; i < lookback; i++) {
            KLine k = inputKlines.get(i);
            features[i][0] = (float) (k.open / basePrice);
            features[i][1] = (float) (k.high / basePrice);
            features[i][2] = (float) (k.low / basePrice);
            features[i][3] = (float) (k.close / basePrice);
            features[i][4] = (float) Math.log1p(k.volume);
            features[i][5] = (float) Math.log1p(k.amount);
        }
        return features;
    }
    
    private PredictResponse buildResponse(List<KLine> klines, float[][] output, PredictRequest request) {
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
        int predLen = Math.min(request.getPredLen(), output.length);
        List<PredictResponse.KLineItem> predicted = new ArrayList<>();
        LocalDate lastDate = klines.get(klines.size() - 1).dateTime.toLocalDate();
        for (int i = 0; i < predLen; i++) {
            LocalDate predDate = TradeDateUtils.nextTradingDay(lastDate, i + 1);
            predicted.add(PredictResponse.KLineItem.builder()
                    .d(predDate.toString())
                    .o(Math.round(output[i][0] * 100) / 100.0)
                    .h(Math.round(output[i][1] * 100) / 100.0)
                    .l(Math.round(output[i][2] * 100) / 100.0)
                    .c(Math.round(output[i][3] * 100) / 100.0)
                    .v((long) output[i][4])
                    .a(Math.round(output[i][5] * 100) / 100.0)
                    .build());
        }
        
        // 构建摘要
        double currentPrice = klines.get(klines.size() - 1).close;
        double lastPred = predicted.get(predicted.size() - 1).getC();
        double changePct = (lastPred - currentPrice) / currentPrice * 100;
        String trend = changePct > 2 ? "看涨 📈" : (changePct < -2 ? "看跌 📉" : "震荡 ➡️");
        double low = predicted.stream().mapToDouble(PredictResponse.KLineItem::getL).min().orElse(0);
        double high = predicted.stream().mapToDouble(PredictResponse.KLineItem::getH).max().orElse(0);
        
        PredictResponse.Summary summary = PredictResponse.Summary.builder()
                .currentPrice(Math.round(currentPrice * 100) / 100.0)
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
        if (predictor != null) predictor.close();
        if (model != null) model.close();
    }
    
    /**
     * 特征转换器
     */
    private static class FeatureTranslator implements Translator<float[][], float[][]> {
        
        @Override
        public NDList processInput(TranslatorContext ctx, float[][] input) {
            NDManager manager = ctx.getNDManager();
            Shape shape = new Shape(input.length, input[0].length);
            NDArray array = manager.create(input)
                                   .reshape(shape)
                                   .toType(DataType.FLOAT32, false);
            return new NDList(array);
        }
        
        @Override
        public float[][] processOutput(TranslatorContext ctx, NDList list) {
            NDArray array = list.get(0);
            float[] flat = array.toFloatArray();
            int rows = (int) array.getShape().get(0);
            int cols = (int) array.getShape().get(1);
            float[][] result = new float[rows][cols];
            for (int i = 0; i < rows; i++) {
                System.arraycopy(flat, i * cols, result[i], 0, cols);
            }
            return result;
        }
    }
}