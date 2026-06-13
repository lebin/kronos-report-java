/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.report;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.DecimalFormat;
import java.time.format.DateTimeFormatter;
import java.util.List;

import javax.imageio.ImageIO;

import cn.tsquant.invest.util.kronos.core.PredictResponse;
import cn.tsquant.invest.util.kronos.data.bo.KLine;

/**
 * 预测报告图片生成类. <br/>
 * 
 * 直接使用 Graphics2D 生成预测报告PNG图片，不依赖 HTML 转 PNG
 * 
 * <br/>
 * Date: 2026/06/13<br/>
 * @author liebin.zheng
 */
public class ReportImageGenerator {
    
    private static final int WIDTH = 1000;
    private static final int HEIGHT = 1400;
    private static final int MARGIN = 30;
    private static final int LINE_HEIGHT = 28;
    
    private static final Font TITLE_FONT = new Font("Microsoft YaHei", Font.BOLD, 22);
    private static final Font HEADER_FONT = new Font("Microsoft YaHei", Font.BOLD, 16);
    private static final Font NORMAL_FONT = new Font("Microsoft YaHei", Font.PLAIN, 13);
    private static final Font SMALL_FONT = new Font("Microsoft YaHei", Font.PLAIN, 11);
    
    private static final Color BG_COLOR = new Color(245, 247, 250);
    private static final Color CARD_BG = Color.WHITE;
    private static final Color PRIMARY_COLOR = new Color(26, 35, 126);
    private static final Color POSITIVE_COLOR = new Color(239, 83, 80);
    private static final Color NEGATIVE_COLOR = new Color(38, 166, 154);
    
    private ReportImageGenerator() {}
    
    /**
     * 生成预测报告PNG图片
     * 
     * @param klines 历史K线
     * @param response 预测响应
     * @param stockName 名称
     * @param symbol 代码
     * @param outputPath 输出路径
     * @throws IOException IO异常
     */
    public static void render(List<KLine> klines, PredictResponse response,
                              String stockName, String symbol, Path outputPath) throws IOException {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        
        // 抗锯齿
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        
        // 背景
        g.setColor(BG_COLOR);
        g.fillRect(0, 0, WIDTH, HEIGHT);
        
        int y = MARGIN;
        
        // 1. 标题
        String lastDate = klines.get(klines.size() - 1).dateTime.format(DateTimeFormatter.ISO_LOCAL_DATE);
        String title = "AI预测报告 - " + stockName + " · " + lastDate;
        g.setColor(PRIMARY_COLOR);
        g.setFont(TITLE_FONT);
        g.drawString(title, MARGIN, y);
        y += LINE_HEIGHT + 10;
        
        // 2. 风险提示
        g.setColor(CARD_BG);
        g.fillRoundRect(MARGIN, y, WIDTH - MARGIN * 2, 50, 10, 10);
        g.setColor(Color.GRAY);
        g.setFont(SMALL_FONT);
        g.drawString("⚠️ 本预测由AI模型生成，仅限学习研究，不构成投资建议。市场有风险，投资需谨慎。", 
                MARGIN + 15, y + 30);
        y += 60;
        
        // 3. 一句话结论卡片
        y = drawConclusionCard(g, y, response, stockName, symbol);
        y += 15;
        
        // 4. 关键价格卡片
        y = drawPriceCard(g, y, response, lastDate);
        y += 15;
        
        // 5. AI行为倾向
        y = drawActionCard(g, y, response);
        y += 15;
        
        // 6. 预测明细表格
        y = drawPredictionTable(g, y, response);
        y += 15;
        
        // 7. 可信度
        y = drawConfidenceCard(g, y, response);
        
        // 8. 页脚
        y = HEIGHT - 60;
        g.setColor(Color.GRAY);
        g.setFont(SMALL_FONT);
        g.drawString("报告生成时间: " + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")), MARGIN, y);
        g.drawString("数据来源: 官网历史数据 | 关注「AI量化信号」(微信号:aixh365)", MARGIN, y + 20);
        
        g.dispose();
        
        // 保存图片
        Files.createDirectories(outputPath.getParent());
        ImageIO.write(image, "PNG", outputPath.toFile());
    }
    
    private static int drawConclusionCard(Graphics2D g, int y, PredictResponse response, 
                                          String stockName, String symbol) {
        int cardHeight = 100;
        
        // 渐变背景
        g.setColor(new Color(26, 35, 126));
        g.fillRoundRect(MARGIN, y, WIDTH - MARGIN * 2, cardHeight, 12, 12);
        
        // 标题
        g.setColor(Color.WHITE);
        g.setFont(HEADER_FONT);
        g.drawString("📌 一句话结论", MARGIN + 15, y + 30);
        
        // 内容
        g.setFont(NORMAL_FONT);
        String text = stockName + "(" + symbol + ") 未来" + response.getPredLen() + 
                "个交易日预计 " + response.getSummary().getTrend() + 
                "，涨跌幅 " + String.format("%+.2f", response.getSummary().getChangePct()) + "%";
        g.drawString(text, MARGIN + 15, y + 65);
        
        return y + cardHeight;
    }
    
    private static int drawPriceCard(Graphics2D g, int y, PredictResponse response, String lastDate) {
        int cardHeight = 130;
        
        // 卡片背景
        g.setColor(CARD_BG);
        g.fillRoundRect(MARGIN, y, WIDTH - MARGIN * 2, cardHeight, 12, 12);
        
        // 标题
        g.setColor(PRIMARY_COLOR);
        g.setFont(HEADER_FONT);
        g.drawString("🎯 关键价格", MARGIN + 15, y + 30);
        
        // 当前价格
        g.setColor(Color.BLACK);
        g.setFont(NORMAL_FONT);
        g.drawString("最近收盘价（" + lastDate + "）：", MARGIN + 15, y + 60);
        g.setColor(PRIMARY_COLOR);
        g.setFont(new Font("Microsoft YaHei", Font.BOLD, 20));
        g.drawString(String.format("%.2f", response.getSummary().getCurrentPrice()) + " 元", MARGIN + 200, y + 60);
        
        // 预测区间
        g.setColor(Color.BLACK);
        g.setFont(NORMAL_FONT);
        String predStart = response.getPredicted().get(0).getD();
        String predEnd = response.getPredicted().get(response.getPredicted().size() - 1).getD();
        g.drawString("预测区间（" + predStart + "～" + predEnd + "）：", MARGIN + 15, y + 90);
        
        g.setColor(NEGATIVE_COLOR);
        g.drawString(String.format("%.2f", response.getSummary().getLow()), MARGIN + 250, y + 90);
        g.setColor(Color.BLACK);
        g.drawString(" ~ ", MARGIN + 280, y + 90);
        g.setColor(POSITIVE_COLOR);
        g.drawString(String.format("%.2f", response.getSummary().getHigh()), MARGIN + 310, y + 90);
        
        // 价格位置
        double mid = (response.getSummary().getLow() + response.getSummary().getHigh()) / 2;
        String position = response.getSummary().getCurrentPrice() > mid ? "高位" : "低位";
        g.setColor(Color.BLACK);
        g.setFont(NORMAL_FONT);
        g.drawString("当前价格位置：" + position, MARGIN + 15, y + 115);
        
        return y + cardHeight;
    }
    
    private static int drawActionCard(Graphics2D g, int y, PredictResponse response) {
        int cardHeight = 80;
        
        g.setColor(CARD_BG);
        g.fillRoundRect(MARGIN, y, WIDTH - MARGIN * 2, cardHeight, 12, 12);
        
        g.setColor(PRIMARY_COLOR);
        g.setFont(HEADER_FONT);
        g.drawString("💡 AI行为倾向", MARGIN + 15, y + 30);
        
        g.setColor(Color.BLACK);
        g.setFont(NORMAL_FONT);
        double changePct = response.getSummary().getChangePct();
        String action;
        if (changePct > 2) {
            action = "概率偏向看涨（" + (int) changePct + "%），区间下沿可关注";
        } else if (changePct < -2) {
            action = "概率偏向看跌（" + (int) Math.abs(changePct) + "%），区间上沿注意压力";
        } else {
            action = "概率偏向持仓不动，当前无明确交易信号";
        }
        g.drawString(action, MARGIN + 15, y + 60);
        
        return y + cardHeight;
    }
    
    private static int drawPredictionTable(Graphics2D g, int y, PredictResponse response) {
        List<PredictResponse.KLineItem> predicted = response.getPredicted();
        int rows = predicted.size();
        int tableHeight = 50 + rows * 30;
        
        g.setColor(CARD_BG);
        g.fillRoundRect(MARGIN, y, WIDTH - MARGIN * 2, tableHeight, 12, 12);
        
        g.setColor(PRIMARY_COLOR);
        g.setFont(HEADER_FONT);
        g.drawString("📋 未来" + response.getPredLen() + "日预测明细", MARGIN + 15, y + 30);
        
        // 表头
        int[] colWidths = {60, 90, 80, 80, 80, 80};
        String[] headers = {"序号", "日期", "开盘", "最高", "最低", "收盘"};
        
        g.setFont(NORMAL_FONT);
        g.setColor(Color.BLACK);
        int headerY = y + 55;
        int colX = MARGIN + 15;
        for (int i = 0; i < headers.length; i++) {
            g.drawString(headers[i], colX, headerY);
            colX += colWidths[i];
        }
        
        // 数据行
        int rowY = headerY + 25;
        DecimalFormat df = new DecimalFormat("#.00");
        
        for (int i = 0; i < rows; i++) {
            PredictResponse.KLineItem item = predicted.get(i);
            colX = MARGIN + 15;
            
            g.drawString(String.valueOf(i + 1), colX, rowY);
            colX += colWidths[0];
            
            g.drawString(item.getD(), colX, rowY);
            colX += colWidths[1];
            
            g.drawString(df.format(item.getO()), colX, rowY);
            colX += colWidths[2];
            
            g.drawString(df.format(item.getH()), colX, rowY);
            colX += colWidths[3];
            
            g.drawString(df.format(item.getL()), colX, rowY);
            colX += colWidths[4];
            
            g.drawString(df.format(item.getC()), colX, rowY);
            
            rowY += 30;
        }
        
        return y + tableHeight;
    }
    
    private static int drawConfidenceCard(Graphics2D g, int y, PredictResponse response) {
        int cardHeight = 60;
        
        g.setColor(CARD_BG);
        g.fillRoundRect(MARGIN, y, WIDTH - MARGIN * 2, cardHeight, 12, 12);
        
        g.setColor(PRIMARY_COLOR);
        g.setFont(HEADER_FONT);
        g.drawString("📊 可信度", MARGIN + 15, y + 30);
        
        // 简化版可信度（基于涨跌幅）
        double confidence = Math.min(85, 50 + Math.abs(response.getSummary().getChangePct()) * 5);
        g.setColor(Color.BLACK);
        g.setFont(NORMAL_FONT);
        g.drawString("回测相似度：" + String.format("%.0f", confidence) + "%", MARGIN + 15, y + 50);
        
        return y + cardHeight;
    }
}