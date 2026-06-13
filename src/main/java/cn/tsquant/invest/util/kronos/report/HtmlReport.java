/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.report;

import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import cn.tsquant.invest.util.kronos.core.PredictResponse;
import cn.tsquant.invest.util.kronos.data.bo.KLine;

/**
 * HTML报告生成类. <br/>
 * 
 * 使用Thymeleaf模板生成HTML格式的预测报告
 * 
 * <br/>
 * Date: 2026/06/10<br/>
 * @author liebin.zheng
 */
public class HtmlReport {
    
    private static final TemplateEngine templateEngine;
    
    static {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("/templates/");
        resolver.setSuffix(".html");
        resolver.setCharacterEncoding("UTF-8");
        templateEngine = new TemplateEngine();
        templateEngine.setTemplateResolver(resolver);
    }
    
    private HtmlReport() {}
    
    /**
     * 生成HTML报告
     * 
     * @param klines 历史K线
     * @param response 预测响应
     * @param backtest 回测结果
     * @param symbol 代码
     * @param stockName 名称
     * @param lookback 回溯窗口
     * @param predLen 预测步数
     * @param outputPath 输出路径
     * @param imgTrendBase64 趋势图Base64
     * @param imgKlineBase64 K线图Base64
     * @param imgBacktestBase64 回测图Base64
     * @throws Exception 异常
     */
    public static void generate(List<KLine> klines, PredictResponse response,
                                Backtest.BacktestResult backtest, String symbol, String stockName,
                                int lookback, int predLen, Path outputPath,
                                String imgTrendBase64, String imgKlineBase64, String imgBacktestBase64) throws Exception {
        Context ctx = new Context();
        
        // 基本信息
        ctx.setVariable("stockName", stockName != null ? stockName : symbol);
        ctx.setVariable("lastDate", klines.get(klines.size() - 1).dateTime.toLocalDate().toString());
        ctx.setVariable("predLen", predLen);
        
        // 预测摘要
        ctx.setVariable("trend", response.getSummary().getTrend());
        ctx.setVariable("changePct", String.format("%+.2f", response.getSummary().getChangePct()));
        ctx.setVariable("lowPrice", String.format("%.2f", response.getSummary().getLow()));
        ctx.setVariable("highPrice", String.format("%.2f", response.getSummary().getHigh()));
        ctx.setVariable("currentPrice", String.format("%.2f", response.getSummary().getCurrentPrice()));
        ctx.setVariable("predStartDate", response.getPredicted().get(0).getD());
        ctx.setVariable("predEndDate", response.getPredicted().get(response.getPredicted().size() - 1).getD());
        
        // 回测结果
        ctx.setVariable("accuracy", String.format("%.1f", backtest.accuracy));
        ctx.setVariable("mape", String.format("%.2f", backtest.mape));
        ctx.setVariable("backtestCount", backtest.records.size());
        
        // 表格数据
        List<Map<String, String>> tableRows = new ArrayList<>();
        for (int i = 0; i < response.getPredicted().size(); i++) {
            var p = response.getPredicted().get(i);
            Map<String, String> row = new HashMap<>();
            row.put("date", p.getD());
            row.put("open", String.format("%.2f", p.getO()));
            row.put("high", String.format("%.2f", p.getH()));
            row.put("low", String.format("%.2f", p.getL()));
            row.put("close", String.format("%.2f", p.getC()));
            tableRows.add(row);
        }
        ctx.setVariable("tableRows", tableRows);
        
        // 图表
        ctx.setVariable("imgTrend", "data:image/png;base64," + imgTrendBase64);
        ctx.setVariable("imgKline", "data:image/png;base64," + imgKlineBase64);
        ctx.setVariable("imgBacktest", backtest.records.isEmpty() ? null : "data:image/png;base64," + imgBacktestBase64);
        ctx.setVariable("changePctDouble", response.getSummary().getChangePct());
        
        String html = templateEngine.process("simple_report", ctx);
        try (FileWriter writer = new FileWriter(outputPath.toFile())) {
            writer.write(html);
        }
    }
    
    /**
     * 生成预测报告PNG图片（不依赖HTML）
     * 
     * @param klines 历史K线
     * @param response 预测响应
     * @param symbol 代码
     * @param stockName 名称
     * @param outputPath 输出路径
     * @throws IOException IO异常
     */
    public static void generatePng(List<KLine> klines, PredictResponse response,
                                    String symbol, String stockName, Path outputPath) throws IOException {
        ReportImageGenerator.render(klines, response, stockName, symbol, outputPath);
    }
    
}