/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.briefing;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;

/**
 * 简报配置类. <br/>
 * 
 * 配置简报相关的指数列表、自选股、预测参数、引流文案等
 * 
 * <br/>
 * Date: 2026/06/10<br/>
 * @author liebin.zheng
 */
public class BriefingConfig {
    
    private BriefingConfig() {}
    
    /** 简报输出根目录 */
    public static final Path OUTPUT_ROOT = Paths.get("/home/liebin/dev/data/report/AI简报");
    
    /** 指数代码列表 */
    public static final List<String> INDEX_CODES = List.of(
        "zs_000001", "zs_399001", "zs_399006", "zs_899050"
    );
    
    /** 指数名称映射 */
    public static final Map<String, String> INDEX_NAMES = Map.of(
        "zs_000001", "上证指数",
        "zs_399001", "深证成指",
        "zs_399006", "创业板指",
        "zs_899050", "北证50"
    );
    
    /** 自选个股代码列表 */
    public static final List<String> STOCK_CODES = List.of();
    
    /** 基准指数（用于判断个股强弱） */
    public static final String BENCHMARK_INDEX = "zs_000001";
    
    /** 热门个股数量 */
    public static final int HOT_STOCKS_TOP_N = 5;
    
    /** 预测参数 */
    public static final int LOOKBACK = 512;
    public static final int PRED_LEN = 5;
    public static final double T = 0.6;
    public static final double TOP_P = 0.8;
    public static final int SAMPLE_COUNT = 5;
    public static final String TOKENIZER = "2k";
    public static final String MODEL = "mini";
    
    /** 量化小提示文案 */
    public static final String QUANT_TIP = "📊 想查个股、基金、期货或指数的AI预测报告？关注后直接回复代码，试试：`000001`、`510050`、`IM2606`、`zs_000001`。";
    
    /** 今日话题模板 */
    public static final String DAILY_TOPIC = "你对明天的行情怎么看？欢迎留言分享你的观点。";
    
    /** 风险提示 */
    public static final String RISK_NOTE = "本报告由AI模型生成，仅限学习研究，不构成投资建议，市场有风险，投资需谨慎。";
}