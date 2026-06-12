/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.report;

import cn.tsquant.invest.util.kronos.core.PredictResponse;
import cn.tsquant.invest.util.kronos.data.bo.KLine;
import org.knowm.xchart.*;
import org.knowm.xchart.style.Styler;
import org.knowm.xchart.style.markers.SeriesMarkers;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * 图表生成类. <br/>
 * 
 * 使用 XChart 生成趋势图、K线图、回测对比图
 * 
 * <br/>
 * Date: 2026/06/10<br/>
 * @author liebin.zheng
 */
public class ChartGenerator {
    
    private ChartGenerator() {}
    
    /**
     * 绘制趋势图
     * 
     * @param history 历史K线
     * @param response 预测响应
     * @param symbol 代码
     * @param stockName 名称
     * @param savePath 保存路径
     * @throws IOException IO异常
     */
    public static void plotTrend(List<KLine> history, PredictResponse response,
                                 String symbol, String stockName, Path savePath) throws IOException {
        int histCount = Math.min(80, history.size());
        List<KLine> hist = history.subList(history.size() - histCount, history.size());
        
        List<Double> histDates = new ArrayList<>();
        List<Double> histCloses = new ArrayList<>();
        for (int i = 0; i < hist.size(); i++) {
            histDates.add((double) i);
            histCloses.add(hist.get(i).close);
        }
        
        List<Double> predDates = new ArrayList<>();
        List<Double> predCloses = new ArrayList<>();
        int offset = histDates.size();
        for (int i = 0; i < response.getPredicted().size(); i++) {
            predDates.add((double) (offset + i));
            predCloses.add(response.getPredicted().get(i).getC());
        }
        
        XYChart chart = new XYChartBuilder()
                .width(800).height(500)
                .title(stockName != null ? stockName : symbol)
                .xAxisTitle("时间").yAxisTitle("价格").build();
        chart.getStyler().setLegendPosition(Styler.LegendPosition.InsideNW);
        
        XYSeries histSeries = chart.addSeries("历史", histDates, histCloses);
        histSeries.setLineColor(java.awt.Color.GRAY);
        histSeries.setMarker(SeriesMarkers.NONE);
        
        XYSeries predSeries = chart.addSeries("预测", predDates, predCloses);
        predSeries.setLineColor(java.awt.Color.BLUE);
        predSeries.setMarker(SeriesMarkers.CIRCLE);
        
        // 添加当前价水平线
        double currentPrice = response.getSummary().getCurrentPrice();
        chart.addSeries("当前价", new double[]{histDates.get(histDates.size() - 1), predDates.get(predDates.size() - 1)},
                new double[]{currentPrice, currentPrice}).setLineColor(java.awt.Color.RED);
        
        BitmapEncoder.saveBitmap(chart, savePath.toString(), BitmapEncoder.BitmapFormat.PNG);
    }
    
    /**
     * 绘制K线图
     * 
     * @param history 历史K线
     * @param response 预测响应
     * @param symbol 代码
     * @param stockName 名称
     * @param savePath 保存路径
     * @throws IOException IO异常
     */
    public static void plotKline(List<KLine> history, PredictResponse response,
                                 String symbol, String stockName, Path savePath) throws IOException {
        int histCount = Math.min(80, history.size());
        List<KLine> hist = history.subList(history.size() - histCount, history.size());
        
        OHLCChart chart = new OHLCChartBuilder()
                .width(800).height(500)
                .title((stockName != null ? stockName : symbol) + " K线图")
                .xAxisTitle("时间").yAxisTitle("价格").build();
        chart.getStyler().setLegendPosition(Styler.LegendPosition.InsideNW);
        
        List<Double> dates = new ArrayList<>();
        List<Double> opens = new ArrayList<>();
        List<Double> highs = new ArrayList<>();
        List<Double> lows = new ArrayList<>();
        List<Double> closes = new ArrayList<>();
        
        // 历史K线
        for (int i = 0; i < hist.size(); i++) {
            dates.add((double) i);
            opens.add(hist.get(i).open);
            highs.add(hist.get(i).high);
            lows.add(hist.get(i).low);
            closes.add(hist.get(i).close);
        }
        
        // 预测K线
        int offset = dates.size();
        for (int i = 0; i < response.getPredicted().size(); i++) {
            var p = response.getPredicted().get(i);
            dates.add((double) (offset + i));
            opens.add(p.getO());
            highs.add(p.getH());
            lows.add(p.getL());
            closes.add(p.getC());
        }
        
        chart.addSeries("K线", dates, opens, highs, lows, closes);
        BitmapEncoder.saveBitmap(chart, savePath.toString(), BitmapEncoder.BitmapFormat.PNG);
    }
    
    /**
     * 绘制回测对比图
     * 
     * @param result 回测结果
     * @param symbol 代码
     * @param stockName 名称
     * @param savePath 保存路径
     * @throws IOException IO异常
     */
    public static void plotBacktest(Backtest.BacktestResult result, String symbol, 
                                     String stockName, Path savePath) throws IOException {
        if (result.records.isEmpty()) return;
        
        List<String> dates = result.records.stream()
                .map(r -> r.date.toLocalDate().toString())
                .collect(java.util.stream.Collectors.toList());
        List<Double> actuals = result.records.stream()
                .mapToDouble(r -> r.actual).boxed()
                .collect(java.util.stream.Collectors.toList());
        List<Double> predicted = result.records.stream()
                .mapToDouble(r -> r.predicted).boxed()
                .collect(java.util.stream.Collectors.toList());
        
        XYChart chart = new XYChartBuilder()
                .width(800).height(500)
                .title((stockName != null ? stockName : symbol) + " 回测对比")
                .xAxisTitle("日期").yAxisTitle("价格").build();
        chart.getStyler().setXAxisLabelRotation(45);
        chart.getStyler().setLegendPosition(Styler.LegendPosition.InsideNW);
        
        chart.addSeries("实际", dates, actuals).setLineColor(java.awt.Color.BLACK);
        chart.addSeries("预测", dates, predicted).setLineColor(java.awt.Color.RED);
        
        BitmapEncoder.saveBitmap(chart, savePath.toString(), BitmapEncoder.BitmapFormat.PNG);
    }
}