/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.briefing;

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
import java.util.List;
import java.util.Map;

import javax.imageio.ImageIO;

import cn.tsquant.invest.util.kronos.core.PredictResponse;

/**
 * 简报图片生成类. <br/>
 * 
 * 直接使用 Graphics2D 生成简报PNG图片，不依赖 HTML 转 PNG
 * 
 * <br/>
 * Date: 2026/06/13<br/>
 * @author liebin.zheng
 */
public class BriefingImageGenerator {
    
    private static final int WIDTH = 1200;
    private static final int HEIGHT = 1600;
    private static final int MARGIN = 30;
    private static final int LINE_HEIGHT = 28;
    
    private static final Font TITLE_FONT = new Font("Microsoft YaHei", Font.BOLD, 24);
    private static final Font HEADER_FONT = new Font("Microsoft YaHei", Font.BOLD, 18);
    private static final Font NORMAL_FONT = new Font("Microsoft YaHei", Font.PLAIN, 14);
    private static final Font SMALL_FONT = new Font("Microsoft YaHei", Font.PLAIN, 12);
    
    private static final Color BG_COLOR = new Color(245, 247, 250);
    private static final Color CARD_BG = Color.WHITE;
    private static final Color PRIMARY_COLOR = new Color(26, 35, 126);
    private static final Color POSITIVE_COLOR = new Color(239, 83, 80);
    private static final Color NEGATIVE_COLOR = new Color(38, 166, 154);
    
    private BriefingImageGenerator() {}
    
    /**
     * 生成简报PNG图片
     * 
     * @param content 简报内容
     * @param outputPath 输出路径
     * @throws IOException IO异常
     */
    @SuppressWarnings("unchecked")
    public static void render(Map<String, Object> content, Path outputPath) throws IOException {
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
        String title = (String) content.get("title");
        String nextTradeDate = (String) content.get("nextTradeDate");
        g.setColor(PRIMARY_COLOR);
        g.setFont(TITLE_FONT);
        g.drawString(title + " · " + nextTradeDate, MARGIN, y);
        y += LINE_HEIGHT + 10;
        
        // 2. 风险提示
        String riskNote = (String) content.get("riskNote");
        y = drawCard(g, y, "⚠️ 风险提示", riskNote);
        y += 10;
        
        // 3. 一句话结论
        var indexPredictions = (Map<String, PredictResponse>) content.get("indexPredictions");
        var indexCodes = (List<String>) content.get("indexCodes");
        var indexNames = (Map<String, String>) content.get("indexNames");
        int predLen = (int) content.get("predLen");
        
        PredictResponse mainPred = indexPredictions.get(indexCodes.get(0));
        String summaryText = String.format("未来%d个交易日，%s 预计 %s，涨跌幅 %+.2f%%，区间 %.2f ~ %.2f。",
                predLen,
                indexNames.get(indexCodes.get(0)),
                mainPred.getSummary().getTrend(),
                mainPred.getSummary().getChangePct(),
                mainPred.getSummary().getLow(),
                mainPred.getSummary().getHigh());
        
        String actionText = mainPred.getSummary().getChangePct() > 0.02 ? "概率偏向看涨" :
                            (mainPred.getSummary().getChangePct() < -0.02 ? "概率偏向看跌" : "概率偏向持仓不动");
        
        y = drawSummaryCard(g, y, "📌 一句话结论", summaryText, actionText);
        y += 10;
        
        // 4. 大盘预测表格
        y = drawIndexTable(g, y, content);
        y += 10;
        
        // 5. 个股预测
        List<Map<String, Object>> stocks = (List<Map<String, Object>>) content.get("stocks");
        if (!stocks.isEmpty()) {
            y = drawStockTable(g, y, stocks, predLen);
            y += 10;
        }
        
        // 6. 量化小提示
        String quantTip = (String) content.get("quantTip");
        y = drawCard(g, y, "🧠 量化小提示", quantTip);
        y += 10;
        
        // 7. 今日话题
        String dailyTopic = (String) content.get("dailyTopic");
        y = drawCard(g, y, "💬 今日话题", dailyTopic);
        
        // 8. 页脚
        y = HEIGHT - 80;
        g.setColor(Color.GRAY);
        g.setFont(SMALL_FONT);
        g.drawString("报告生成时间: " + java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")), MARGIN, y);
        g.drawString("数据来源: 官网历史数据 | 关注「AI量化信号」(微信号:aixh365)", MARGIN, y + 20);
        
        g.dispose();
        
        // 保存图片
        Files.createDirectories(outputPath.getParent());
        ImageIO.write(image, "PNG", outputPath.toFile());
    }
    
    private static int drawCard(Graphics2D g, int y, String title, String content) {
        int cardHeight = 80;
        // 计算内容所需高度
        FontMetrics fm = g.getFontMetrics(NORMAL_FONT);
        int textLines = (int) Math.ceil((double) fm.stringWidth(content) / (WIDTH - MARGIN * 2 - 40)) + 1;
        cardHeight = 50 + textLines * LINE_HEIGHT;
        
        // 卡片背景
        g.setColor(CARD_BG);
        g.fillRoundRect(MARGIN, y, WIDTH - MARGIN * 2, cardHeight, 12, 12);
        
        // 标题
        g.setColor(PRIMARY_COLOR);
        g.setFont(HEADER_FONT);
        g.drawString(title, MARGIN + 15, y + 30);
        
        // 内容
        g.setColor(Color.DARK_GRAY);
        g.setFont(NORMAL_FONT);
        drawWrappedText(g, content, MARGIN + 15, y + 60, WIDTH - MARGIN * 2 - 40, LINE_HEIGHT);
        
        return y + cardHeight;
    }
    
    private static int drawSummaryCard(Graphics2D g, int y, String title, String summary, String action) {
        int cardHeight = 120;
        
        // 渐变背景
        g.setColor(new Color(26, 35, 126));
        g.fillRoundRect(MARGIN, y, WIDTH - MARGIN * 2, cardHeight, 12, 12);
        
        // 标题
        g.setColor(Color.WHITE);
        g.setFont(HEADER_FONT);
        g.drawString(title, MARGIN + 15, y + 30);
        
        // 总结内容
        g.setFont(NORMAL_FONT);
        g.drawString(summary, MARGIN + 15, y + 65);
        
        // 行为倾向
        g.setFont(SMALL_FONT);
        g.setColor(new Color(255, 255, 255, 200));
        g.drawString("🤖 AI 行为倾向：" + action, MARGIN + 15, y + 95);
        
        return y + cardHeight;
    }
    
    private static int drawIndexTable(Graphics2D g, int y, Map<String, Object> content) {
        @SuppressWarnings("unchecked")
        Map<String, PredictResponse> indexPredictions = (Map<String, PredictResponse>) content.get("indexPredictions");
        @SuppressWarnings("unchecked")
        List<String> indexCodes = (List<String>) content.get("indexCodes");
        @SuppressWarnings("unchecked")
        Map<String, String> indexNames = (Map<String, String>) content.get("indexNames");
        int predLen = (int) content.get("predLen");
        
        int rows = indexCodes.size();
        int tableHeight = 50 + rows * 32;
        
        // 卡片背景
        g.setColor(CARD_BG);
        g.fillRoundRect(MARGIN, y, WIDTH - MARGIN * 2, tableHeight, 12, 12);
        
        // 标题
        g.setColor(PRIMARY_COLOR);
        g.setFont(HEADER_FONT);
        g.drawString("🎯 大盘未来" + predLen + "日预测", MARGIN + 15, y + 30);
        
        // 表头
        int colX = MARGIN + 15;
        int[] colWidths = {100, 80, 100, 120, 80};
        String[] headers = {"指数", "最近收盘", "预测涨跌幅", "预测区间", "趋势"};
        
        g.setFont(NORMAL_FONT);
        g.setColor(Color.BLACK);
        int headerY = y + 55;
        for (int i = 0; i < headers.length; i++) {
            g.drawString(headers[i], colX, headerY);
            colX += colWidths[i];
        }
        
        // 数据行
        int rowY = headerY + 25;
        DecimalFormat df = new DecimalFormat("#.00");
        
        for (String code : indexCodes) {
            PredictResponse pred = indexPredictions.get(code);
            colX = MARGIN + 15;
            
            g.drawString(indexNames.get(code), colX, rowY);
            colX += colWidths[0];
            
            g.drawString(df.format(pred.getSummary().getCurrentPrice()), colX, rowY);
            colX += colWidths[1];
            
            // 涨跌幅颜色
            double changePct = pred.getSummary().getChangePct();
            g.setColor(changePct > 0 ? POSITIVE_COLOR : (changePct < 0 ? NEGATIVE_COLOR : Color.BLACK));
            g.drawString(df.format(changePct) + "%", colX, rowY);
            g.setColor(Color.BLACK);
            colX += colWidths[2];
            
            g.drawString(df.format(pred.getSummary().getLow()) + " ~ " + df.format(pred.getSummary().getHigh()), colX, rowY);
            colX += colWidths[3];
            
            g.drawString(pred.getSummary().getTrend(), colX, rowY);
            
            rowY += 28;
        }
        
        return y + tableHeight;
    }
    
    private static int drawStockTable(Graphics2D g, int y, List<Map<String, Object>> stocks, int predLen) {
        int rows = stocks.size();
        int tableHeight = 50 + rows * 32;
        
        // 卡片背景
        g.setColor(CARD_BG);
        g.fillRoundRect(MARGIN, y, WIDTH - MARGIN * 2, tableHeight, 12, 12);
        
        // 标题
        g.setColor(PRIMARY_COLOR);
        g.setFont(HEADER_FONT);
        g.drawString("🔥 个股未来" + predLen + "日预测", MARGIN + 15, y + 30);
        
        // 表头
        int[] colWidths = {100, 80, 100, 120, 80, 80};
        String[] headers = {"名称", "代码", "预测涨跌幅", "预测区间", "趋势", "相对大盘"};
        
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
        
        for (Map<String, Object> stock : stocks) {
            colX = MARGIN + 15;
            
            g.drawString((String) stock.get("name"), colX, rowY);
            colX += colWidths[0];
            
            g.drawString((String) stock.get("code"), colX, rowY);
            colX += colWidths[1];
            
            double changePct = (double) stock.get("changePct");
            g.setColor(changePct > 0 ? POSITIVE_COLOR : (changePct < 0 ? NEGATIVE_COLOR : Color.BLACK));
            g.drawString(df.format(changePct) + "%", colX, rowY);
            g.setColor(Color.BLACK);
            colX += colWidths[2];
            
            double low = (double) stock.get("low");
            double high = (double) stock.get("high");
            g.drawString(df.format(low) + " ~ " + df.format(high), colX, rowY);
            colX += colWidths[3];
            
            g.drawString((String) stock.get("trend"), colX, rowY);
            colX += colWidths[4];
            
            g.drawString((String) stock.get("strength"), colX, rowY);
            
            rowY += 28;
        }
        
        return y + tableHeight;
    }
    
    private static void drawWrappedText(Graphics2D g, String text, int x, int y, int maxWidth, int lineHeight) {
        FontMetrics fm = g.getFontMetrics();
        String[] words = text.split(" ");
        StringBuilder line = new StringBuilder();
        
        for (String word : words) {
            if (fm.stringWidth(line.toString() + word) < maxWidth) {
                if (line.length() > 0) {
                    line.append(" ");
                }
                line.append(word);
            } else {
                g.drawString(line.toString(), x, y);
                y += lineHeight;
                line = new StringBuilder(word);
            }
        }
        if (line.length() > 0) {
            g.drawString(line.toString(), x, y);
        }
    }
}