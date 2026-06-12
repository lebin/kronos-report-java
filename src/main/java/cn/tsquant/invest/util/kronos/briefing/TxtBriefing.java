/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.briefing;

import cn.tsquant.invest.util.kronos.core.PredictResponse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * TXT简报渲染类. <br/>
 * 
 * 将简报内容渲染为TXT格式
 * 
 * <br/>
 * Date: 2026/06/10<br/>
 * @author liebin.zheng
 */
public class TxtBriefing {
    
    private TxtBriefing() {}
    
    /**
     * 渲染TXT简报
     * 
     * @param content 简报内容
     * @throws IOException IO异常
     */
    @SuppressWarnings("unchecked")
    public static void render(Map<String, Object> content) throws IOException {
        List<String> lines = new ArrayList<>();
        
        // 头部
        lines.add("🤖 AI量化简报 · " + content.get("nextTradeDate"));
        lines.add("基于Kronos金融大模型预测数据 生成 | 公众号：AI量化信号");
        lines.add("");
        
        // 一句话结论
        var indexPredictions = (Map<String, PredictResponse>) content.get("indexPredictions");
        var indexCodes = (List<String>) content.get("indexCodes");
        var indexNames = (Map<String, String>) content.get("indexNames");
        
        var mainPred = indexPredictions.get(indexCodes.get(0));
        lines.add("📌 一句话结论");
        lines.add("");
        lines.add(String.format("未来%d个交易日，%s 预计 %s，涨跌幅 %+.2f%%，区间 %.2f ~ %.2f。",
            content.get("predLen"),
            indexNames.get(indexCodes.get(0)),
            mainPred.getSummary().getTrend(),
            mainPred.getSummary().getChangePct(),
            mainPred.getSummary().getLow(),
            mainPred.getSummary().getHigh()));
        lines.add("");
        lines.add("🤖 AI 行为倾向：" + (mainPred.getSummary().getChangePct() > 2 ? "概率偏向看涨" : 
            (mainPred.getSummary().getChangePct() < -2 ? "概率偏向看跌" : "概率偏向持仓不动")));
        lines.add("");
        lines.add("");
        
        // 大盘预测
        lines.add("🎯 大盘未来" + content.get("predLen") + "日预测");
        lines.add("");
        for (String code : indexCodes) {
            var pred = indexPredictions.get(code);
            lines.add(String.format("• %s：预测涨跌幅 %+.2f%%，区间 %.2f ~ %.2f（%s）",
                indexNames.get(code),
                pred.getSummary().getChangePct(),
                pred.getSummary().getLow(),
                pred.getSummary().getHigh(),
                pred.getSummary().getTrend()));
        }
        lines.add("");
        lines.add("");
        
        // 个股预测
        var stocks = (List<Map<String, Object>>) content.get("stocks");
        if (!stocks.isEmpty()) {
            lines.add("🔥 个股未来" + content.get("predLen") + "日预测");
            lines.add("");
            for (var stk : stocks) {
                lines.add(String.format("• %s(%s)：预测涨跌幅 %+.2f%%，区间 %.2f ~ %.2f（%s %s）",
                    stk.get("name"), stk.get("code"),
                    (double) stk.get("changePct"),
                    (double) stk.get("low"), (double) stk.get("high"),
                    stk.get("trend"), stk.get("strength")));
                lines.add("");
            }
            lines.add("");
        }
        
        // 量化小提示
        lines.add("🧠 量化小提示");
        lines.add((String) content.get("quantTip"));
        lines.add("");
        lines.add("");
        
        // 明日预告
        lines.add("🔍 明日预告");
        lines.add("下一期简报将于明早准时推送，继续追踪大盘及热门个股的AI预测走势。");
        lines.add("👉 关注公众号，不再错过。");
        lines.add("");
        lines.add("💬 今日话题");
        lines.add((String) content.get("dailyTopic"));
        lines.add("");
        lines.add("📌 想要更多？");
        lines.add("✅ 关注公众号「AI量化信号」→ 每日免费收到这份简报");
        lines.add("✅ 回复“体验”→ 新用户免费领取30天订阅权益");
        lines.add("✅ 回复“订阅”→ 查看19.9元/月的完整权益");
        lines.add("");
        lines.add("📢 觉得有用？转发给朋友，凭截图可领3天订阅权益（上限3次）");
        lines.add("");
        lines.add("");
        
        // 风险提示
        lines.add("⚠️ 风险提示");
        lines.add((String) content.get("riskNote"));
        lines.add("");
        lines.add("");
        
        // 公众号
        lines.add("📱 公众号：AI量化信号 (微信号:aixh365)");
        
        Path output = BriefingConfig.OUTPUT_ROOT.resolve(
            content.get("lastTradeDate") + "/AI量化简报_" + 
            content.get("lastTradeDate").toString().replace("-", "") + ".txt");
        Files.createDirectories(output.getParent());
        Files.write(output, lines);
    }
}