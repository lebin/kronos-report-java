/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.report;

import cn.tsquant.invest.util.kronos.core.PredictResponse;
import cn.tsquant.invest.util.kronos.data.bo.KLine;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * TXT报告生成类. <br/>
 * 
 * 生成文本格式的预测报告
 * 
 * <br/>
 * Date: 2026/06/10<br/>
 * @author liebin.zheng
 */
public class TxtReport {
    
    private TxtReport() {}
    
    /**
     * 生成TXT报告
     * 
     * @param klines 历史K线
     * @param response 预测响应
     * @param backtest 回测结果
     * @param symbol 代码
     * @param stockName 名称
     * @param lookback 回溯窗口
     * @param predLen 预测步数
     * @param outputPath 输出路径
     * @throws IOException IO异常
     */
    public static void generate(List<KLine> klines, PredictResponse response,
                                Backtest.BacktestResult backtest, String symbol, String stockName,
                                int lookback, int predLen, Path outputPath) throws IOException {
        List<String> lines = new ArrayList<>();
        String title = "AI预测报告 - " + (stockName != null ? stockName : symbol);
        lines.add(title);
        lines.add("");
        
        // 一句话结论
        lines.add("📌 一句话结论");
        lines.add("");
        lines.add(String.format("未来%d个交易日，%s 预计 %s，涨跌幅 %+.2f%%，区间 %.2f ~ %.2f。",
                predLen, stockName != null ? stockName : symbol,
                response.getSummary().getTrend(),
                response.getSummary().getChangePct(),
                response.getSummary().getLow(),
                response.getSummary().getHigh()));
        lines.add("");
        lines.add(String.format("🤖 AI 行为倾向：%s", 
                response.getSummary().getChangePct() > 2 ? "概率偏向看涨" : 
                (response.getSummary().getChangePct() < -2 ? "概率偏向看跌" : "概率偏向持仓不动")));
        lines.add("");
        
        // 关键价格
        lines.add("🎯 关键价格");
        lines.add(String.format("最近收盘价（%s）：%.2f 元",
                klines.get(klines.size() - 1).dateTime.toLocalDate(), response.getSummary().getCurrentPrice()));
        lines.add(String.format("预测区间（%s～%s）：%.2f ~ %.2f 元",
                response.getPredicted().get(0).getD(),
                response.getPredicted().get(response.getPredicted().size() - 1).getD(),
                response.getSummary().getLow(),
                response.getSummary().getHigh()));
        lines.add("");
        
//        // 历史回测准确率
//        lines.add("📊 历史回测准确率");
//        lines.add(String.format("方向准确率：%.1f%%", backtest.accuracy));
//        lines.add(String.format("平均误差：%.2f%%", backtest.mape));
//        lines.add("");
        
        // 预测明细
        lines.add(String.format("📋 未来%d日预测明细", predLen));
        lines.add("日期\t开盘\t最高\t最低\t收盘");
        for (PredictResponse.KLineItem p : response.getPredicted()) {
            lines.add(String.format("%s\t%.2f\t%.2f\t%.2f\t%.2f",
                    p.getD(), p.getO(), p.getH(), p.getL(), p.getC()));
        }
        lines.add("");
        
        // 风险提示
        lines.add("⚠️ 风险提示");
        lines.add("本预测由AI模型生成，仅限学习研究，不构成投资建议。市场有风险，投资需谨慎。");
        
        Files.write(outputPath, lines);
    }
}