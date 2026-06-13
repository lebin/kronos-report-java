/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.report;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.RenderingHints;
import java.awt.geom.Line2D;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.apache.batik.anim.dom.SVGDOMImplementation;
import org.apache.batik.svggen.SVGGraphics2D;
import org.apache.batik.transcoder.TranscoderException;
import org.apache.batik.transcoder.TranscoderInput;
import org.apache.batik.transcoder.TranscoderOutput;
import org.apache.batik.transcoder.image.PNGTranscoder;
import org.w3c.dom.DOMImplementation;
import org.w3c.dom.Document;

import cn.tsquant.invest.util.kronos.core.PredictResponse;
import cn.tsquant.invest.util.kronos.data.bo.KLine;

/**
 * 图表生成类（使用 Apache Batik 1.19 + SVG）. <br/>
 * 
 * 生成趋势图、K线图、回测对比图，输出 PNG 格式
 * 
 * <br/>
 * Date: 2026/06/13<br/>
 * @author liebin.zheng
 */
public class ChartGenerator {
    
    private static final int CHART_WIDTH = 1000;
    private static final int CHART_HEIGHT = 600;
    private static final int MARGIN_TOP = 50;
    private static final int MARGIN_BOTTOM = 60;
    private static final int MARGIN_LEFT = 70;
    private static final int MARGIN_RIGHT = 50;
    
    private static final Font TITLE_FONT = new Font("Microsoft YaHei", Font.BOLD, 16);
    private static final Font AXIS_FONT = new Font("Microsoft YaHei", Font.PLAIN, 11);
    private static final Font LABEL_FONT = new Font("Microsoft YaHei", Font.PLAIN, 10);
    
    private static final Color BG_COLOR = Color.WHITE;
    private static final Color GRID_COLOR = new Color(220, 220, 220);
    private static final Color HIST_COLOR = new Color(26, 35, 126);      // 深蓝色
    private static final Color PRED_COLOR = new Color(66, 165, 245);    // 亮蓝色
    private static final Color ACTUAL_COLOR = Color.BLACK;
    private static final Color TREND_LINE_COLOR = new Color(239, 83, 80); // 红色
    private static final Color AREA_COLOR = new Color(66, 165, 245, 60);  // 半透明
    
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("MM-dd");
    private static final DecimalFormat PRICE_FORMAT = new DecimalFormat("#.00");
    
    private ChartGenerator() {}
    
    /**
     * 绘制趋势图
     */
    public static void plotTrend(List<KLine> history, PredictResponse response,
                                 String symbol, String stockName, Path savePath) throws IOException, TranscoderException {
        // 准备数据
        int histCount = Math.min(80, history.size());
        List<KLine> hist = history.subList(history.size() - histCount, history.size());
        
        double[] histValues = hist.stream().mapToDouble(k -> k.close).toArray();
        double[] predValues = response.getPredicted().stream().mapToDouble(p -> p.getC()).toArray();
        
        // 计算Y轴范围
        double minValue = Double.MAX_VALUE;
        double maxValue = Double.MIN_VALUE;
        for (double v : histValues) { minValue = Math.min(minValue, v); maxValue = Math.max(maxValue, v); }
        for (double v : predValues) { minValue = Math.min(minValue, v); maxValue = Math.max(maxValue, v); }
        double padding = (maxValue - minValue) * 0.1;
        double yMin = minValue - padding;
        double yMax = maxValue + padding;
        
        // X轴位置计算
        int totalPoints = histValues.length + predValues.length;
        double xStep = (double) (CHART_WIDTH - MARGIN_LEFT - MARGIN_RIGHT) / (totalPoints - 1);
        
        // 创建 SVG 文档
        DOMImplementation domImpl = SVGDOMImplementation.getDOMImplementation();
        Document doc = domImpl.createDocument(SVGDOMImplementation.SVG_NAMESPACE_URI, "svg", null);
        SVGGraphics2D svgGenerator = new SVGGraphics2D(doc);
        svgGenerator.setSVGCanvasSize(new java.awt.Dimension(CHART_WIDTH, CHART_HEIGHT));
        
        // 设置抗锯齿
        svgGenerator.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        svgGenerator.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        
        // 绘制背景
        svgGenerator.setColor(BG_COLOR);
        svgGenerator.fillRect(0, 0, CHART_WIDTH, CHART_HEIGHT);
        
        // 绘制网格和Y轴刻度
        drawGridAndYAxis(svgGenerator, yMin, yMax);
        
        // 绘制X轴
        drawXAxisTrend(svgGenerator, hist, response);
        
        // 绘制历史价格线
        drawPolyline(svgGenerator, histValues, 0, xStep, yMin, yMax, HIST_COLOR, 2.0f);
        
        // 绘制预测价格线（虚线）
        drawDashedPolyline(svgGenerator, predValues, histValues.length, xStep, yMin, yMax, PRED_COLOR, 2.0f);
        
        // 绘制当前价水平线
        double currentPrice = response.getSummary().getCurrentPrice();
        drawHorizontalLine(svgGenerator, currentPrice, yMin, yMax, TREND_LINE_COLOR, 1.5f);
        
        // 添加当前价标签
        int currentX = (int) ((histValues.length - 1) * xStep + MARGIN_LEFT);
        int currentY = calculateY(currentPrice, yMin, yMax);
        svgGenerator.setColor(TREND_LINE_COLOR);
        svgGenerator.setFont(LABEL_FONT);
        svgGenerator.drawString("当前价: " + PRICE_FORMAT.format(currentPrice), currentX + 5, currentY - 5);
        
        // 绘制预测区间（浅色区域）
        drawPredictionArea(svgGenerator, response, histValues.length, xStep, yMin, yMax);
        
        // 添加预测开始分隔线
        int splitX = (int) ((histValues.length - 1) * xStep + MARGIN_LEFT);
        svgGenerator.setColor(Color.GRAY);
        svgGenerator.setStroke(new BasicStroke(1.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 1.0f, new float[]{5, 5}, 0));
        svgGenerator.drawLine(splitX, MARGIN_TOP, splitX, CHART_HEIGHT - MARGIN_BOTTOM);
        svgGenerator.setFont(LABEL_FONT);
        svgGenerator.drawString("预测开始", splitX + 5, MARGIN_TOP + 15);
        
        // 绘制标题
        svgGenerator.setColor(Color.BLACK);
        svgGenerator.setFont(TITLE_FONT);
        String title = (stockName != null ? stockName : symbol) + " - 价格趋势";
        int titleWidth = svgGenerator.getFontMetrics().stringWidth(title);
        svgGenerator.drawString(title, (CHART_WIDTH - titleWidth) / 2, 25);
        
        // 添加图例
        drawLegend(svgGenerator);
        
        // 保存为 PNG
        saveAsPNG(svgGenerator, savePath);
    }
    
    /**
     * 绘制K线图
     */
    public static void plotKline(List<KLine> history, PredictResponse response,
                                 String symbol, String stockName, Path savePath) throws IOException, TranscoderException {
        int histCount = Math.min(60, history.size());
        List<KLine> hist = history.subList(history.size() - histCount, history.size());
        
        // 计算Y轴范围（包含预测数据）
        double minValue = Double.MAX_VALUE;
        double maxValue = Double.MIN_VALUE;
        for (KLine k : hist) {
            minValue = Math.min(minValue, k.low);
            maxValue = Math.max(maxValue, k.high);
        }
        for (var p : response.getPredicted()) {
            minValue = Math.min(minValue, p.getL());
            maxValue = Math.max(maxValue, p.getH());
        }
        double padding = (maxValue - minValue) * 0.1;
        double yMin = minValue - padding;
        double yMax = maxValue + padding;
        
        int totalPoints = hist.size() + response.getPredicted().size();
        double xStep = (double) (CHART_WIDTH - MARGIN_LEFT - MARGIN_RIGHT) / (totalPoints - 1);
        
        DOMImplementation domImpl = SVGDOMImplementation.getDOMImplementation();
        Document doc = domImpl.createDocument(SVGDOMImplementation.SVG_NAMESPACE_URI, "svg", null);
        SVGGraphics2D svgGenerator = new SVGGraphics2D(doc);
        svgGenerator.setSVGCanvasSize(new java.awt.Dimension(CHART_WIDTH, CHART_HEIGHT));
        svgGenerator.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        
        svgGenerator.setColor(BG_COLOR);
        svgGenerator.fillRect(0, 0, CHART_WIDTH, CHART_HEIGHT);
        
        drawGridAndYAxis(svgGenerator, yMin, yMax);
        drawXAxisKline(svgGenerator, hist, response);
        
        double candleWidth = Math.max(6, xStep * 0.6);
        
        // ========== 绘制历史K线 ==========
        for (int i = 0; i < hist.size(); i++) {
            KLine k = hist.get(i);
            int x = (int) (i * xStep + MARGIN_LEFT);
            int yHigh = calculateY(k.high, yMin, yMax);
            int yLow = calculateY(k.low, yMin, yMax);
            int yOpen = calculateY(k.open, yMin, yMax);
            int yClose = calculateY(k.close, yMin, yMax);
            
            boolean isUp = k.close >= k.open;
            Color candleColor = isUp ? new Color(239, 83, 80) : new Color(38, 166, 154);
            
            // 影线
            svgGenerator.setColor(candleColor);
            svgGenerator.setStroke(new BasicStroke(1.0f));
            svgGenerator.draw(new Line2D.Double(x, yHigh, x, yLow));
            
            // 实体
            int yTop = Math.min(yOpen, yClose);
            int yBottom = Math.max(yOpen, yClose);
            int height = Math.max(1, yBottom - yTop);
            svgGenerator.setColor(candleColor);
            svgGenerator.fillRect((int)(x - candleWidth / 2), yTop, (int)candleWidth, height);
            
            // 实体边框
            svgGenerator.setColor(Color.BLACK);
            svgGenerator.drawRect((int)(x - candleWidth / 2), yTop, (int)candleWidth, height);
        }
        
        // ========== 绘制预测K线 ==========
        int offset = hist.size();
        for (int i = 0; i < response.getPredicted().size(); i++) {
            var p = response.getPredicted().get(i);
            int x = (int) ((offset + i) * xStep + MARGIN_LEFT);
            int yHigh = calculateY(p.getH(), yMin, yMax);
            int yLow = calculateY(p.getL(), yMin, yMax);
            int yOpen = calculateY(p.getO(), yMin, yMax);
            int yClose = calculateY(p.getC(), yMin, yMax);
            
            boolean isUp = p.getC() >= p.getO();
            Color candleColor = isUp ? new Color(66, 165, 245, 180) : new Color(158, 158, 158, 180);
            Color borderColor = isUp ? new Color(66, 165, 245) : new Color(158, 158, 158);
            
            // 影线
            svgGenerator.setColor(borderColor);
            svgGenerator.setStroke(new BasicStroke(1.0f));
            svgGenerator.draw(new Line2D.Double(x, yHigh, x, yLow));
            
            // 实体（半透明填充）
            int yTop = Math.min(yOpen, yClose);
            int yBottom = Math.max(yOpen, yClose);
            int height = Math.max(1, yBottom - yTop);
            svgGenerator.setColor(candleColor);
            svgGenerator.fillRect((int)(x - candleWidth / 2), yTop, (int)candleWidth, height);
            
            // 实体边框（虚线表示预测）
            svgGenerator.setColor(borderColor);
            svgGenerator.setStroke(new BasicStroke(1.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 1.0f, new float[]{4, 4}, 0));
            svgGenerator.drawRect((int)(x - candleWidth / 2), yTop, (int)candleWidth, height);
        }
        
        // 添加预测开始分隔线
        int splitX = (int) ((hist.size() - 1) * xStep + MARGIN_LEFT);
        svgGenerator.setColor(Color.GRAY);
        svgGenerator.setStroke(new BasicStroke(1.0f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 1.0f, new float[]{5, 5}, 0));
        svgGenerator.drawLine(splitX, MARGIN_TOP, splitX, CHART_HEIGHT - MARGIN_BOTTOM);
        svgGenerator.setFont(LABEL_FONT);
        svgGenerator.drawString("预测开始", splitX + 5, MARGIN_TOP + 15);
        
        // 标题
        svgGenerator.setColor(Color.BLACK);
        svgGenerator.setFont(TITLE_FONT);
        String title = (stockName != null ? stockName : symbol) + " K线图";
        int titleWidth = svgGenerator.getFontMetrics().stringWidth(title);
        svgGenerator.drawString(title, (CHART_WIDTH - titleWidth) / 2, 25);
        
        saveAsPNG(svgGenerator, savePath);
    }
    
    /**
     * 绘制回测对比图
     */
    public static void plotBacktest(Backtest.BacktestResult result, String symbol,
                                     String stockName, Path savePath) throws IOException, TranscoderException {
        if (result.records.isEmpty()) return;
        
        int n = result.records.size();
        double[] actualValues = result.records.stream().mapToDouble(r -> r.actual).toArray();
        double[] predValues = result.records.stream().mapToDouble(r -> r.predicted).toArray();
        
        double minValue = Double.MAX_VALUE;
        double maxValue = Double.MIN_VALUE;
        for (int i = 0; i < n; i++) {
            minValue = Math.min(minValue, Math.min(actualValues[i], predValues[i]));
            maxValue = Math.max(maxValue, Math.max(actualValues[i], predValues[i]));
        }
        double padding = (maxValue - minValue) * 0.1;
        double yMin = minValue - padding;
        double yMax = maxValue + padding;
        
        double xStep = (double) (CHART_WIDTH - MARGIN_LEFT - MARGIN_RIGHT) / (n - 1);
        
        DOMImplementation domImpl = SVGDOMImplementation.getDOMImplementation();
        Document doc = domImpl.createDocument(SVGDOMImplementation.SVG_NAMESPACE_URI, "svg", null);
        SVGGraphics2D svgGenerator = new SVGGraphics2D(doc);
        svgGenerator.setSVGCanvasSize(new java.awt.Dimension(CHART_WIDTH, CHART_HEIGHT));
        svgGenerator.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        
        svgGenerator.setColor(BG_COLOR);
        svgGenerator.fillRect(0, 0, CHART_WIDTH, CHART_HEIGHT);
        
        drawGridAndYAxis(svgGenerator, yMin, yMax);
        
        // X轴
        svgGenerator.setColor(Color.BLACK);
        svgGenerator.setFont(AXIS_FONT);
        for (int i = 0; i < n; i++) {
            int x = (int) (i * xStep + MARGIN_LEFT);
            if (i % Math.max(1, n / 10) == 0 || i == n - 1) {
                svgGenerator.drawString(String.valueOf(i + 1), x - 10, CHART_HEIGHT - MARGIN_BOTTOM + 20);
            }
        }
        svgGenerator.drawString("回测序号", (CHART_WIDTH - MARGIN_LEFT - MARGIN_RIGHT) / 2 + MARGIN_LEFT, CHART_HEIGHT - MARGIN_BOTTOM + 40);
        
        // 实际值线
        drawPolyline(svgGenerator, actualValues, 0, xStep, yMin, yMax, ACTUAL_COLOR, 2.0f);
        
        // 预测值线（虚线）
        drawDashedPolyline(svgGenerator, predValues, 0, xStep, yMin, yMax, PRED_COLOR, 2.0f);
        
        // 标题
        svgGenerator.setColor(Color.BLACK);
        svgGenerator.setFont(TITLE_FONT);
        String title = (stockName != null ? stockName : symbol) + " - 回测对比";
        int titleWidth = svgGenerator.getFontMetrics().stringWidth(title);
        svgGenerator.drawString(title, (CHART_WIDTH - titleWidth) / 2, 25);
        
        // 图例
        svgGenerator.setFont(LABEL_FONT);
        svgGenerator.setColor(ACTUAL_COLOR);
        svgGenerator.fillRect(CHART_WIDTH - 100, 60, 12, 12);
        svgGenerator.setColor(Color.BLACK);
        svgGenerator.drawString("实际", CHART_WIDTH - 85, 70);
        svgGenerator.setColor(PRED_COLOR);
        svgGenerator.fillRect(CHART_WIDTH - 100, 85, 12, 12);
        svgGenerator.setColor(Color.BLACK);
        svgGenerator.drawString("预测", CHART_WIDTH - 85, 95);
        
        saveAsPNG(svgGenerator, savePath);
    }
    
    // ==================== 辅助方法 ====================
    
    private static void drawGridAndYAxis(SVGGraphics2D g, double yMin, double yMax) {
        g.setColor(GRID_COLOR);
        g.setStroke(new BasicStroke(0.5f));
        
        int yTickCount = 8;
        for (int i = 0; i <= yTickCount; i++) {
            double yValue = yMin + (yMax - yMin) * i / yTickCount;
            int y = calculateY(yValue, yMin, yMax);
            g.drawLine(MARGIN_LEFT, y, CHART_WIDTH - MARGIN_RIGHT, y);
            
            g.setColor(Color.BLACK);
            g.setFont(AXIS_FONT);
            g.drawString(PRICE_FORMAT.format(yValue), 5, y + 4);
            g.setColor(GRID_COLOR);
        }
        
        // Y轴标题
        g.setColor(Color.BLACK);
        g.setFont(AXIS_FONT);
        g.drawString("价格", MARGIN_LEFT - 35, (CHART_HEIGHT - MARGIN_TOP - MARGIN_BOTTOM) / 2 + MARGIN_TOP);
    }
    
    private static void drawXAxisTrend(SVGGraphics2D g, List<KLine> hist, PredictResponse response) {
        g.setColor(Color.BLACK);
        g.setFont(AXIS_FONT);
        
        int totalPoints = hist.size() + response.getPredicted().size();
        double xStep = (double) (CHART_WIDTH - MARGIN_LEFT - MARGIN_RIGHT) / (totalPoints - 1);
        
        // 固定间隔显示日期（每隔15个像素显示一个）
        int interval = (int) (80 / xStep);  // 大约每隔80像素显示一个
        if (interval < 1) interval = 1;
        
        // 历史日期
        for (int i = 0; i < hist.size(); i++) {
            if (i % interval == 0 || i == hist.size() - 1) {
                int x = (int) (i * xStep + MARGIN_LEFT);
                String date = hist.get(i).dateTime.toLocalDate().format(DATE_FORMATTER);
                g.drawString(date, x - 15, CHART_HEIGHT - MARGIN_BOTTOM + 20);
            }
        }
        
        // 预测日期（只显示最后一个）
        int predSize = response.getPredicted().size();
        if (predSize > 0) {
            int lastPredX = (int) ((hist.size() + predSize - 1) * xStep + MARGIN_LEFT);
            LocalDate lastDateObj = hist.get(hist.size() - 1).dateTime.toLocalDate();
            LocalDate lastPredDate = lastDateObj.plusDays(predSize);
            g.drawString(lastPredDate.format(DATE_FORMATTER), lastPredX - 15, CHART_HEIGHT - MARGIN_BOTTOM + 20);
        }
        
        g.drawString("日期", (CHART_WIDTH - MARGIN_LEFT - MARGIN_RIGHT) / 2 + MARGIN_LEFT, CHART_HEIGHT - MARGIN_BOTTOM + 40);
    }
    
    private static void drawXAxisKline(SVGGraphics2D g, List<KLine> hist, PredictResponse response) {
        g.setColor(Color.BLACK);
        g.setFont(AXIS_FONT);
        
        int totalPoints = hist.size() + response.getPredicted().size();
        double xStep = (double) (CHART_WIDTH - MARGIN_LEFT - MARGIN_RIGHT) / (totalPoints - 1);
        
        // 固定间隔显示日期（每隔15个像素显示一个）
        int interval = (int) (80 / xStep);
        if (interval < 1) interval = 1;
        
        // 历史日期
        for (int i = 0; i < hist.size(); i++) {
            if (i % interval == 0 || i == hist.size() - 1) {
                int x = (int) (i * xStep + MARGIN_LEFT);
                String date = hist.get(i).dateTime.toLocalDate().format(DATE_FORMATTER);
                g.drawString(date, x - 15, CHART_HEIGHT - MARGIN_BOTTOM + 20);
            }
        }
        
        // 预测日期（只显示最后一个）
        int predSize = response.getPredicted().size();
        if (predSize > 0) {
            int lastPredX = (int) ((hist.size() + predSize - 1) * xStep + MARGIN_LEFT);
            LocalDate lastDateObj = hist.get(hist.size() - 1).dateTime.toLocalDate();
            LocalDate lastPredDate = lastDateObj.plusDays(predSize);
            g.drawString(lastPredDate.format(DATE_FORMATTER), lastPredX - 15, CHART_HEIGHT - MARGIN_BOTTOM + 20);
        }
        
        g.drawString("日期", (CHART_WIDTH - MARGIN_LEFT - MARGIN_RIGHT) / 2 + MARGIN_LEFT, CHART_HEIGHT - MARGIN_BOTTOM + 40);
    }
    
    private static void drawPolyline(SVGGraphics2D g, double[] values, int startIdx, 
                                      double xStep, double yMin, double yMax, Color color, float strokeWidth) {
        g.setColor(color);
        g.setStroke(new BasicStroke(strokeWidth));
        
        int prevX = -1, prevY = -1;
        for (int i = 0; i < values.length; i++) {
            int x = (int) ((startIdx + i) * xStep + MARGIN_LEFT);
            int y = calculateY(values[i], yMin, yMax);
            if (prevX != -1) {
                g.drawLine(prevX, prevY, x, y);
            }
            prevX = x;
            prevY = y;
        }
    }
    
    private static void drawDashedPolyline(SVGGraphics2D g, double[] values, int startIdx,
                                            double xStep, double yMin, double yMax, Color color, float strokeWidth) {
        g.setColor(color);
        g.setStroke(new BasicStroke(strokeWidth, BasicStroke.CAP_BUTT, BasicStroke.JOIN_BEVEL, 1.0f, new float[]{8, 5}, 0));
        
        int prevX = -1, prevY = -1;
        for (int i = 0; i < values.length; i++) {
            int x = (int) ((startIdx + i) * xStep + MARGIN_LEFT);
            int y = calculateY(values[i], yMin, yMax);
            if (prevX != -1) {
                g.drawLine(prevX, prevY, x, y);
            }
            prevX = x;
            prevY = y;
        }
    }
    
    private static void drawHorizontalLine(SVGGraphics2D g, double value, double yMin, double yMax, Color color, float strokeWidth) {
        int y = calculateY(value, yMin, yMax);
        g.setColor(color);
        g.setStroke(new BasicStroke(strokeWidth));
        g.drawLine(MARGIN_LEFT, y, CHART_WIDTH - MARGIN_RIGHT, y);
    }
    
    private static void drawPredictionArea(SVGGraphics2D g, PredictResponse response, 
                                            int offset, double xStep, double yMin, double yMax) {
        g.setColor(AREA_COLOR);
        
        int startX = (int) (offset * xStep + MARGIN_LEFT);
        int endX = (int) ((offset + response.getPredicted().size() - 1) * xStep + MARGIN_LEFT);
        
        int yTop = calculateY(response.getSummary().getHigh(), yMin, yMax);
        int yBottom = calculateY(response.getSummary().getLow(), yMin, yMax);
        
        if (endX > startX && yBottom > yTop) {
            g.fillRect(startX, yTop, endX - startX, yBottom - yTop);
        }
    }
    
    private static void drawLegend(SVGGraphics2D g) {
        int legendX = CHART_WIDTH - 100;
        int legendY = 60;
        
        g.setFont(LABEL_FONT);
        
        g.setColor(HIST_COLOR);
        g.fillRect(legendX, legendY, 12, 12);
        g.setColor(Color.BLACK);
        g.drawString("历史", legendX + 15, legendY + 10);
        
        g.setColor(PRED_COLOR);
        g.fillRect(legendX, legendY + 25, 12, 12);
        g.setColor(Color.BLACK);
        g.drawString("预测", legendX + 15, legendY + 35);
        
        g.setColor(TREND_LINE_COLOR);
        g.fillRect(legendX, legendY + 50, 12, 12);
        g.setColor(Color.BLACK);
        g.drawString("当前价", legendX + 15, legendY + 60);
    }
    
    private static int calculateY(double value, double yMin, double yMax) {
        int chartHeight = CHART_HEIGHT - MARGIN_TOP - MARGIN_BOTTOM;
        double ratio = (value - yMin) / (yMax - yMin);
        return (int) (CHART_HEIGHT - MARGIN_BOTTOM - ratio * chartHeight);
    }
    
    private static void saveAsPNG(SVGGraphics2D svgGenerator, Path savePath) throws IOException, TranscoderException {
        // 将 SVG 内容写入内存
        java.io.StringWriter svgWriter = new java.io.StringWriter();
        svgGenerator.stream(svgWriter, true);
        String svgContent = svgWriter.toString();
        
        // 转换为 PNG
        PNGTranscoder transcoder = new PNGTranscoder();
        transcoder.addTranscodingHint(PNGTranscoder.KEY_WIDTH, (float) CHART_WIDTH);
        transcoder.addTranscodingHint(PNGTranscoder.KEY_HEIGHT, (float) CHART_HEIGHT);
        transcoder.addTranscodingHint(PNGTranscoder.KEY_BACKGROUND_COLOR, java.awt.Color.WHITE);
        
        // 使用内存流
        try (java.io.InputStream in = new ByteArrayInputStream(svgContent.getBytes(StandardCharsets.UTF_8));
             OutputStream out = Files.newOutputStream(savePath)) {
            
            TranscoderInput input = new TranscoderInput(in);
            TranscoderOutput output = new TranscoderOutput(out);
            transcoder.transcode(input, output);
        }
    }
}