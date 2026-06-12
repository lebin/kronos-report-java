/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.briefing;

import cn.tsquant.invest.util.kronos.core.PredictorWrapper;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import java.io.FileWriter;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * HTML简报渲染类. <br/>
 * 
 * 将简报内容渲染为HTML格式
 * 
 * <br/>
 * Date: 2026/06/10<br/>
 * @author liebin.zheng
 */
public class HtmlBriefing {
    
    private static final TemplateEngine templateEngine;
    
    static {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("/templates/");
        resolver.setSuffix(".html");
        resolver.setCharacterEncoding("UTF-8");
        templateEngine = new TemplateEngine();
        templateEngine.setTemplateResolver(resolver);
    }
    
    private HtmlBriefing() {}
    
    /**
     * 渲染HTML简报
     * 
     * @param content 简报内容
     * @param outputPath 输出路径
     * @throws Exception 异常
     */
//    @SuppressWarnings("unchecked")
    public static void render(Map<String, Object> content, Path outputPath) throws Exception {
        Context ctx = new Context();
        ctx.setVariable("title", "AI量化简报 · " + content.get("nextTradeDate"));
        ctx.setVariable("date", content.get("nextTradeDate"));
        ctx.setVariable("lastTradeDate", content.get("lastTradeDate"));
        ctx.setVariable("nextTradeDate", content.get("nextTradeDate"));
        ctx.setVariable("predLen", content.get("predLen"));
        ctx.setVariable("indexPredictions", content.get("indexPredictions"));
        ctx.setVariable("indexNames", content.get("indexNames"));
        ctx.setVariable("indexCodes", content.get("indexCodes"));
        ctx.setVariable("stocks", content.get("stocks"));
        ctx.setVariable("quantTip", content.get("quantTip"));
        ctx.setVariable("dailyTopic", content.get("dailyTopic"));
        ctx.setVariable("riskNote", content.get("riskNote"));
        ctx.setVariable("trendImgBase64", content.get("trendImgBase64"));
        ctx.setVariable("klineImgBase64", content.get("klineImgBase64"));
        
        String html = templateEngine.process("briefing_report", ctx);
        try (FileWriter writer = new FileWriter(outputPath.toFile())) {
            writer.write(html);
        }
    }
}