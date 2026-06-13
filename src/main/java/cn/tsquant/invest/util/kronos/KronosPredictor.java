/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos;

import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import cn.tsquant.invest.util.kronos.briefing.BriefingGenerator;
import cn.tsquant.invest.util.kronos.config.KronosConfig;
import cn.tsquant.invest.util.kronos.core.PredictRequest;
import cn.tsquant.invest.util.kronos.core.PredictResponse;
import cn.tsquant.invest.util.kronos.core.PredictorWrapper;
import cn.tsquant.invest.util.kronos.data.DataService;
import cn.tsquant.invest.util.kronos.data.bo.KLine;
import cn.tsquant.invest.util.kronos.report.Backtest;
import cn.tsquant.invest.util.kronos.report.ChartGenerator;
import cn.tsquant.invest.util.kronos.report.HtmlReport;
import cn.tsquant.invest.util.kronos.report.ImageReport;
import cn.tsquant.invest.util.kronos.report.JsonReport;
import cn.tsquant.invest.util.kronos.report.TxtReport;
import cn.tsquant.invest.util.kronos.utils.TradeCalendar;
import cn.tsquant.invest.util.kronos.utils.TradeDateUtils;

/**
 * Kronos-Report 主入口类. <br/>
 * 
 * 提供单次预测和每日简报两种运行模式
 * 命令行参数与 Python 版本 predictor.py 保持一致
 * 
 * <br/>
 * Date: 2026/06/10<br/>
 * @author liebin.zheng
 */
public class KronosPredictor {
    
    // 默认参数（与 Python 版本一致）
    private static final int DEFAULT_LOOKBACK = 512;
    private static final int DEFAULT_PRED_LEN = 5;
    private static final double DEFAULT_T = 0.6;
    private static final double DEFAULT_TOP_P = 0.8;
    private static final int DEFAULT_SAMPLE_COUNT = 5;
    private static final String DEFAULT_TOKENIZER = "2k";
    private static final String DEFAULT_MODEL = "mini";
    private static final String DEFAULT_DEVICE = "auto";
    
    private static ScheduledExecutorService schedulerService = null;
    
    private KronosPredictor() {}
    
    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            printUsage();
            return;
        }
        
        // 解析命令行参数
        String code = null;
        String startDate = null;
        String endDate = null;
        int lookback = DEFAULT_LOOKBACK;
        int predLen = DEFAULT_PRED_LEN;
        double t = DEFAULT_T;
        double topP = DEFAULT_TOP_P;
        int sampleCount = DEFAULT_SAMPLE_COUNT;
        String tokenizer = DEFAULT_TOKENIZER;
        String model = DEFAULT_MODEL;
        String device = DEFAULT_DEVICE;
        boolean noSave = false;
        boolean briefing = false;
        boolean verbose = false;
        boolean scheduler = false;
        boolean schedulerStop = false;
        boolean json = false;
        boolean adjusted = true;
        int schedulerHour = 19;
        int schedulerMinute = 30;
        
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--code": case "-c":
                    code = args[++i];
                    break;
                case "--start-date": case "-s":
                    startDate = args[++i];
                    break;
                case "--end-date": case "-e":
                    endDate = args[++i];
                    break;
                case "--lookback": case "-l":
                    lookback = Integer.parseInt(args[++i]);
                    break;
                case "--pred-len": case "-p":
                    predLen = Integer.parseInt(args[++i]);
                    break;
                case "--t":
                    t = Double.parseDouble(args[++i]);
                    break;
                case "--top-p":
                    topP = Double.parseDouble(args[++i]);
                    break;
                case "--sample-count":
                    sampleCount = Integer.parseInt(args[++i]);
                    break;
                case "--tokenizer":
                    tokenizer = args[++i];
                    break;
                case "--model": case "-m":
                    model = args[++i];
                    break;
                case "--device": case "-d":
                    device = args[++i];
                    break;
                case "--no-save":
                    noSave = true;
                    break;
                case "--briefing":
                    briefing = true;
                    break;
                case "--verbose": case "-v":
                    verbose = true;
                    break;
                case "--scheduler":
                    scheduler = true;
                    break;
                case "--scheduler-stop":
                    schedulerStop = true;
                    break;
                case "--scheduler-hour":
                    schedulerHour = Integer.parseInt(args[++i]);
                    break;
                case "--scheduler-minute":
                    schedulerMinute = Integer.parseInt(args[++i]);
                    break;
                case "--json":
                    json = true;
                    break;
                case "--no-adjusted":
                    adjusted = false;
                    break;
                case "--help": case "-h":
                    printUsage();
                    return;
                default:
                    System.err.println("未知参数: " + args[i]);
                    printUsage();
                    return;
            }
        }
        
        // 简报模式
        if (briefing) {
            BriefingGenerator.generate(verbose);
            return;
        }
        
        // 定时任务
        if (scheduler) {
            startScheduler(schedulerHour, schedulerMinute);
            return;
        }
        
        if (schedulerStop) {
            stopScheduler();
            return;
        }
        
        // 预测模式
        if (code == null) {
            System.err.println("错误: 请指定 --code 参数");
            printUsage();
            return;
        }
        
        runPrediction(code, startDate, endDate, lookback, predLen, t, topP, sampleCount,
                      tokenizer, model, device, adjusted, noSave, verbose, json);
    }
    
    private static void printUsage() {
        System.out.println("用法: java -jar kronos-report.jar [选项]");
        System.out.println();
        System.out.println("预测模式:");
        System.out.println("  --code, -c <代码>           股票/基金/期货/指数代码");
        System.out.println("  --start-date, -s <日期>     开始日期 YYYYMMDD");
        System.out.println("  --end-date, -e <日期>       结束日期 YYYYMMDD");
        System.out.println("  --lookback, -l <整数>       回溯窗口长度 (默认: 512)");
        System.out.println("  --pred-len, -p <整数>       预测步数 (默认: 5)");
        System.out.println("  --t <浮点数>                温度参数 (默认: 0.6)");
        System.out.println("  --top-p <浮点数>            核采样参数 (默认: 0.8)");
        System.out.println("  --sample-count <整数>       采样次数 (默认: 5)");
        System.out.println("  --tokenizer <2k/base>       分词器类型 (默认: 2k)");
        System.out.println("  --model, -m <mini/small/base> 模型类型 (默认: mini)");
        System.out.println("  --device, -d <auto/cuda/cpu/mps> 运行设备 (默认: auto)");
        System.out.println("  --no-save                   不保存文件");
        System.out.println("  --json                      生成JSON数据报告（不生成图表和回测）");
        System.out.println("  --no-adjusted               不复权（默认前复权）");
        System.out.println();
        System.out.println("简报模式:");
        System.out.println("  --briefing                  生成每日简报");
        System.out.println("  --verbose, -v               输出详细日志");
        System.out.println();
        System.out.println("定时任务:");
        System.out.println("  --scheduler                 启动定时任务");
        System.out.println("  --scheduler-stop            停止定时任务");
        System.out.println("  --scheduler-hour <小时>     定时任务小时 (默认: 19)");
        System.out.println("  --scheduler-minute <分钟>   定时任务分钟 (默认: 30)");
        System.out.println();
        System.out.println("示例:");
        System.out.println("  java -jar kronos-report.jar --code 000001");
        System.out.println("  java -jar kronos-report.jar --code 000001 --json");
        System.out.println("  java -jar kronos-report.jar --code RB2505 --lookback 256 --pred-len 10");
        System.out.println("  java -jar kronos-report.jar --briefing");
        System.out.println("  java -jar kronos-report.jar --scheduler");
    }
    
    private static void startScheduler(int hour, int minute) {
        if (schedulerService != null && !schedulerService.isShutdown()) {
            System.out.println("定时任务已在运行");
            return;
        }
        
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime firstRun = LocalDateTime.now()
                .withHour(hour)
                .withMinute(minute)
                .withSecond(0);
        if (firstRun.isBefore(now)) {
            firstRun = firstRun.plusDays(1);
        }
        long initialDelay = Duration.between(now, firstRun).getSeconds();
        long period = 24 * 60 * 60;
        
        schedulerService = Executors.newSingleThreadScheduledExecutor();
        schedulerService.scheduleAtFixedRate(() -> {
            try {
                System.out.println("执行定时简报生成...");
                BriefingGenerator.generate(false);
            } catch (Exception e) {
                System.err.println("定时简报生成失败: " + e.getMessage());
            }
        }, initialDelay, period, TimeUnit.SECONDS);
        
        System.out.printf("定时任务已启动，每日 %02d:%02d 生成简报%n", hour, minute);
        System.out.printf("首次执行时间: %s%n", firstRun);
    }
    
    private static void stopScheduler() {
        if (schedulerService != null && !schedulerService.isShutdown()) {
            schedulerService.shutdown();
            System.out.println("定时任务已停止");
        } else {
            System.out.println("没有运行中的定时任务");
        }
    }
    
    private static void runPrediction(String code, String startDate, String endDate,
                                       int lookback, int predLen, double t, double topP, int sampleCount,
                                       String tokenizer, String model, String device,
                                       boolean adjusted, boolean noSave, boolean verbose, boolean json) throws Exception {
        
        // 创建预测请求
        PredictRequest request = PredictRequest.builder()
                .code(code)
                .startDate(startDate)
                .endDate(endDate)
                .adjusted(adjusted)
                .lookback(lookback)
                .predLen(predLen)
                .t(t)
                .topP(topP)
                .sampleCount(sampleCount)
                .tokenizer(tokenizer)
                .model(model)
                .build();
        
        if (json) {
            runPredictionJson(request, noSave, verbose);
        } else {
            runPredictionFull(request, noSave, verbose);
        }
    }
    
    private static void runPredictionJson(PredictRequest request, boolean noSave, boolean verbose) throws Exception {
        if (verbose) {
            System.out.println("开始预测: " + request.getCode());
            System.out.printf("参数: lookback=%d, pred_len=%d, t=%.1f, top_p=%.1f, sample_count=%d%n",
                    request.getLookback(), request.getPredLen(), request.getT(), request.getTopP(), request.getSampleCount());
            System.out.printf("模型: %s, 复权: %s%n", request.getModelKey(), request.isAdjusted() ? "前复权" : "不复权");
        }
        
        DateTimeFormatter formatter = DateTimeFormatter.BASIC_ISO_DATE;
        
        // 1. 加载数据
        LocalDate end = request.getEndDate() != null ? 
                LocalDate.parse(request.getEndDate(), formatter) : LocalDate.now();
        LocalDate start = request.getStartDate() != null ? 
                LocalDate.parse(request.getStartDate(), formatter) : end.minusDays(400);
        
        List<KLine> klines = DataService.getInstance().getKlines(
                request.getCode(), start, end, request.isAdjusted());
        
        if (verbose) {
            System.out.println("加载 " + klines.size() + " 条K线");
        }
        
        // 2. 执行预测
        PredictorWrapper predictor = new PredictorWrapper();
        PredictResponse response = predictor.predict(request);
        
        if (verbose) {
            System.out.printf("预测结果: 当前价 %.2f → 预测价 %.2f (%+.2f%%) %s%n",
                    response.getSummary().getCurrentPrice(),
                    response.getSummary().getPredictedPrice(),
                    response.getSummary().getChangePct(),
                    response.getSummary().getTrend());
        }
        
        // 3. 获取名称
        String stockName = response.getName();
        
        // 4. 生成JSON报告
        Path outputDir = null;
        if (!noSave) {
            String today = end.toString();
            outputDir = KronosConfig.REPORT_ROOT.resolve(today).resolve(stockName)
                    .resolve(request.getModelKey() + "_" + request.getLookback());
            java.nio.file.Files.createDirectories(outputDir);
        }
        
        Path jsonPath = outputDir != null ? outputDir.resolve("AI预测报告_" + stockName + "_" + end + ".json") : null;
        String json = JsonReport.generateJsonReport(klines, response, request, jsonPath, verbose);
        
        // 5. 输出到控制台
        if (jsonPath != null && !verbose) {
            System.out.println("JSON报告已保存至: " + jsonPath);
        } else if (verbose) {
            System.out.println(json);
            if (jsonPath != null) {
                System.out.println("JSON报告已保存至: " + jsonPath);
            }
        }
    }
    
    private static void runPredictionFull(PredictRequest request, boolean noSave, boolean verbose) throws Exception {
        System.out.println("开始预测: " + request.getCode());
        if (verbose) {
            System.out.printf("参数: lookback=%d, pred_len=%d, t=%.1f, top_p=%.1f, sample_count=%d%n",
                    request.getLookback(), request.getPredLen(), request.getT(), request.getTopP(), request.getSampleCount());
            System.out.printf("模型: %s, 复权: %s%n", request.getModelKey(), request.isAdjusted() ? "前复权" : "不复权");
        }
        
        DateTimeFormatter formatter = DateTimeFormatter.BASIC_ISO_DATE;
        
        // 1. 加载数据
        LocalDate end = request.getEndDate() != null ? 
                LocalDate.parse(request.getEndDate(), formatter) : LocalDate.now();
        LocalDate start = request.getStartDate() != null ? 
                LocalDate.parse(request.getStartDate(), formatter) : end.minusDays(400);
        
        List<KLine> klines = DataService.getInstance().getKlines(
                request.getCode(), start, end, request.isAdjusted());
        System.out.println("加载 " + klines.size() + " 条K线");
        
        // 2. 执行预测
        PredictorWrapper predictor = new PredictorWrapper();
        PredictResponse response = predictor.predict(request);
        
        System.out.printf("预测结果: 当前价 %.2f → 预测价 %.2f (%+.2f%%) %s%n",
                response.getSummary().getCurrentPrice(),
                response.getSummary().getPredictedPrice(),
                response.getSummary().getChangePct(),
                response.getSummary().getTrend());
        
        // 3. 回测
        var backtestResult = Backtest.rollingBacktest(klines, request, predictor, 30);
        System.out.printf("回测准确率: %.1f%%, 平均误差: %.2f%%%n", backtestResult.accuracy, backtestResult.mape);
        
        // 4. 创建输出目录
        String stockName = response.getName();
        Path outputDir = KronosConfig.REPORT_ROOT.resolve(end.toString()).resolve(stockName)
                .resolve(request.getModelKey() + "_" + request.getLookback());
        java.nio.file.Files.createDirectories(outputDir);
        
        if (noSave) {
            System.out.println("报告未保存 (--no-save)");
            return;
        }
        
        // 5. 生成图表
        if (verbose) System.out.println("生成图表...");
        ChartGenerator.plotTrend(klines, response, request.getCode(), stockName, outputDir.resolve(stockName + "_trend.png"));
        ChartGenerator.plotKline(klines, response, request.getCode(), stockName, outputDir.resolve(stockName + "_chart.png"));
        if (!backtestResult.records.isEmpty()) {
            ChartGenerator.plotBacktest(backtestResult, request.getCode(), stockName, outputDir.resolve(stockName + "_backtest.png"));
        }
        
        // 6. 读取图表为Base64（用于HTML）
        String trendBase64 = Base64.getEncoder().encodeToString(
                java.nio.file.Files.readAllBytes(outputDir.resolve(stockName + "_trend.png")));
        String klineBase64 = Base64.getEncoder().encodeToString(
                java.nio.file.Files.readAllBytes(outputDir.resolve(stockName + "_chart.png")));
        String backtestBase64 = backtestResult.records.isEmpty() ? null : Base64.getEncoder().encodeToString(
                java.nio.file.Files.readAllBytes(outputDir.resolve(stockName + "_backtest.png")));
        
        // 7. 生成HTML报告
        HtmlReport.generate(klines, response, backtestResult, request.getCode(), stockName,
                request.getLookback(), request.getPredLen(),
                outputDir.resolve("AI预测报告_" + stockName + "_" + end + ".html"),
                trendBase64, klineBase64, backtestBase64);
        
        // 8. 生成TXT报告
        TxtReport.generate(klines, response, backtestResult, request.getCode(), stockName,
                request.getLookback(), request.getPredLen(),
                outputDir.resolve("AI预测报告_" + stockName + "_" + end + ".txt"));
        
        // 9. 生成PNG图片报告（直接生成，不依赖HTML转PNG）
        try {
            Path pngPath = outputDir.resolve("AI预测报告_" + stockName + "_" + end + ".png");
            ImageReport.generatePng(klines, response, stockName, request.getCode(), pngPath);
            System.out.println("   📷 图片报告: " + pngPath.getFileName());
        } catch (Exception e) {
            System.err.println("PNG生成失败: " + e.getMessage());
            if (verbose) {
                e.printStackTrace();
            }
        }
        
        System.out.println("报告已保存至: " + outputDir);
    }
}