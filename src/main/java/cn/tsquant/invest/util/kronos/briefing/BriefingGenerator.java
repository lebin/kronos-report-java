/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.briefing;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import cn.tsquant.invest.util.kronos.core.PredictRequest;
import cn.tsquant.invest.util.kronos.core.PredictResponse;
import cn.tsquant.invest.util.kronos.core.PredictorWrapper;
import cn.tsquant.invest.util.kronos.data.DataService;
import cn.tsquant.invest.util.kronos.data.bo.KLine;
import cn.tsquant.invest.util.kronos.data.bo.TradeDates;
import cn.tsquant.invest.util.kronos.report.ChartGenerator;
import cn.tsquant.invest.util.kronos.report.ImageReport;
import cn.tsquant.invest.util.kronos.utils.TradeCalendar;

/**
 * 简报生成器类. <br/>
 * 
 * 协调数据获取、预测、图表生成、报告渲染等模块，生成每日简报
 * 
 * <br/>
 * Date: 2026/06/10<br/>
 * @author liebin.zheng
 */
public class BriefingGenerator {
    
    private static final Logger log = LoggerFactory.getLogger(BriefingGenerator.class);
    
    private BriefingGenerator() {}
    
    /**
     * 生成每日简报
     * 
     * @param verbose 是否输出详细日志
     */
    public static void generate(boolean verbose) throws Exception {
        if (verbose) {
            log.info("开始生成每日简报...");
        }
        
        // 1. 获取交易日信息
        TradeCalendar calendar = TradeCalendar.getInstance();
        TradeDates tradeDates = calendar.getTradeDates(LocalDateTime.now());
        LocalDate lastTradeDate = tradeDates.lastTradeDate;
        LocalDate nextTradeDate = tradeDates.nextTradeDate;
        
        if (verbose) {
            log.info("最近交易日: {}, 下一个交易日: {}", lastTradeDate, nextTradeDate);
        }
        
        // 2. 创建预测器
        PredictorWrapper predictor = new PredictorWrapper();
        
        // 3. 获取指数预测数据
        Map<String, PredictResponse> indexPredictions = new HashMap<>();
        
        for (String code : BriefingConfig.INDEX_CODES) {
            try {
                PredictRequest request = PredictRequest.builder()
                        .code(code)
                        .lookback(BriefingConfig.LOOKBACK)
                        .predLen(BriefingConfig.PRED_LEN)
                        .t(BriefingConfig.T)
                        .topP(BriefingConfig.TOP_P)
                        .sampleCount(BriefingConfig.SAMPLE_COUNT)
                        .adjusted(false)
                        .build();
                
                PredictResponse response = predictor.predict(request);
                indexPredictions.put(code, response);
                if (verbose) {
                    log.debug("{} 预测完成", BriefingConfig.INDEX_NAMES.get(code));
                }
            } catch (Exception e) {
                log.warn("预测指数 {} 失败: {}", code, e.getMessage());
            }
        }
        
        // 4. 获取个股数据（热门股）
        DataService dataService = DataService.getInstance();
        var hotStocks = dataService.getHotStocks(BriefingConfig.HOT_STOCKS_TOP_N);
        List<Map<String, Object>> stocks = new ArrayList<>();
        
        // 获取基准指数涨跌幅用于强弱判断
        double benchmarkChange = 0;
        var benchmarkPred = indexPredictions.get(BriefingConfig.BENCHMARK_INDEX);
        if (benchmarkPred != null) {
            benchmarkChange = benchmarkPred.getSummary().getChangePct();
        }
        
        for (var stock : hotStocks) {
            String code = stock.get("code");
            String name = stock.get("name");
            try {
                PredictRequest request = PredictRequest.builder()
                        .code(code)
                        .lookback(BriefingConfig.LOOKBACK)
                        .predLen(BriefingConfig.PRED_LEN)
                        .t(BriefingConfig.T)
                        .topP(BriefingConfig.TOP_P)
                        .sampleCount(BriefingConfig.SAMPLE_COUNT)
                        .adjusted(false)
                        .build();
                
                PredictResponse response = predictor.predict(request);
                
                Map<String, Object> item = new HashMap<>();
                item.put("name", name);
                item.put("code", code);
                item.put("changePct", response.getSummary().getChangePct());
                item.put("low", response.getSummary().getLow());
                item.put("high", response.getSummary().getHigh());
                item.put("trend", response.getSummary().getTrend());
                
                // 相对大盘强度
                if (benchmarkChange != 0) {
                    if (response.getSummary().getChangePct() > benchmarkChange * 1.2) {
                        item.put("strength", "强于大盘");
                    } else if (response.getSummary().getChangePct() < benchmarkChange * 0.8) {
                        item.put("strength", "弱于大盘");
                    } else {
                        item.put("strength", "中性");
                    }
                } else {
                    item.put("strength", "中性");
                }
                stocks.add(item);
            } catch (Exception e) {
                log.warn("预测个股 {} 失败: {}", code, e.getMessage());
            }
        }
        
        // 5. 生成图表（主指数）
        String mainIndexCode = BriefingConfig.INDEX_CODES.get(0);
        var mainPrediction = indexPredictions.get(mainIndexCode);
        
        // 获取历史K线用于图表
        List<KLine> mainHistory = dataService.getKlines(
                mainIndexCode, lastTradeDate.minusDays(400), lastTradeDate, false);
        
        String dateStr = lastTradeDate.toString().replace("-", "");
        Path outDir = BriefingConfig.OUTPUT_ROOT.resolve(lastTradeDate.toString());
        Files.createDirectories(outDir);
        
        String baseFilename = "AI量化简报_" + dateStr;
        
        // 生成趋势图和K线图
        Path trendPath = outDir.resolve(baseFilename + "_trend.png");
        Path klinePath = outDir.resolve(baseFilename + "_kline.png");
        ChartGenerator.plotTrend(mainHistory, mainPrediction, mainIndexCode, 
                BriefingConfig.INDEX_NAMES.get(mainIndexCode), trendPath);
        ChartGenerator.plotKline(mainHistory, mainPrediction, mainIndexCode,
                BriefingConfig.INDEX_NAMES.get(mainIndexCode), klinePath);
        
        // 读取图表为Base64（用于HTML）
        String trendBase64 = Base64.getEncoder().encodeToString(Files.readAllBytes(trendPath));
        String klineBase64 = Base64.getEncoder().encodeToString(Files.readAllBytes(klinePath));
        
        // 6. 构建内容对象
        Map<String, Object> content = new HashMap<>();
        content.put("title", "AI量化简报");
        content.put("date", lastTradeDate.toString());
        content.put("lastTradeDate", lastTradeDate.toString());
        content.put("nextTradeDate", nextTradeDate.toString());
        content.put("predLen", BriefingConfig.PRED_LEN);
        content.put("lookback", BriefingConfig.LOOKBACK);
        content.put("indexPredictions", indexPredictions);
        content.put("indexNames", BriefingConfig.INDEX_NAMES);
        content.put("indexCodes", BriefingConfig.INDEX_CODES);
        content.put("stocks", stocks);
        content.put("quantTip", BriefingConfig.QUANT_TIP);
        content.put("dailyTopic", BriefingConfig.DAILY_TOPIC);
        content.put("riskNote", BriefingConfig.RISK_NOTE);
        content.put("trendImgBase64", trendBase64);
        content.put("klineImgBase64", klineBase64);
        
        // 7. 生成TXT简报
        TxtBriefing.render(content);
        
        // 8. 生成HTML简报
        HtmlBriefing.render(content, outDir.resolve(baseFilename + ".html"));
        
        // 9. 生成PNG图片简报（直接生成，不依赖HTML转PNG）
        Path pngPath = outDir.resolve(baseFilename + ".png");
        try {
            ImageReport.generateBriefingPng(content, pngPath);
            if (verbose) {
                log.info("图片简报已生成: {}", pngPath);
            } else {
                System.out.println("   📷 图片报告: " + baseFilename + ".png");
            }
        } catch (Exception e) {
            if (verbose) {
                log.warn("PNG图片生成失败: {}", e.getMessage());
            } else {
                System.out.println("   ⚠️ 图片生成失败: " + e.getMessage());
            }
        }
        
        if (verbose) {
            log.info("简报生成完成，保存至: {}", outDir);
        } else {
            System.out.println("✅ 简报生成完成");
            System.out.println("   📁 保存目录: " + outDir);
            System.out.println("   🌐 HTML: " + baseFilename + ".html");
            System.out.println("   📝 TXT: " + baseFilename + ".txt");
            System.out.println("   📷 图片: " + baseFilename + ".png");
        }
    }
}