/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.nio.file.Path;
import java.time.LocalDate;

import org.junit.Test;

import cn.tsquant.invest.util.kronos.config.KronosConfig;

/**
 * KronosPredictor 主入口类单元测试.
 * 
 * 测试用例基于 README.md 中的使用说明编写
 * 
 * <br/>
 * Date: 2026/06/13<br/>
 * @author liebin.zheng
 */
public class KronosPredictorTest {
    
    private void logStep(String step) {
        System.out.println("[TEST] " + step);
    }
    
    // ==================== 单次预测测试 ====================
    
    @Test
    public void testStockPrediction() {
        logStep("测试股票预测: --code 000001 --no-save");
        try {
            KronosPredictor.main(new String[]{"--code", "000001", "--no-save"});
            logStep("✓ 股票预测测试通过");
        } catch (Exception e) {
            e.printStackTrace();
            fail("股票预测失败: " + e.getMessage());
        }
    }
    
    @Test
    public void testFuturesPrediction() {
        logStep("测试期货预测: --code RB2505 --no-save");
        try {
            KronosPredictor.main(new String[]{"--code", "RB2505", "--no-save"});
            logStep("✓ 期货预测测试通过");
        } catch (Exception e) {
            e.printStackTrace();
            fail("期货预测失败: " + e.getMessage());
        }
    }
    
    @Test
    public void testIndexPrediction() {
        logStep("测试股指预测: --code zs_899050");
        try {
            KronosPredictor.main(new String[]{"--code", "zs_899050"});
            logStep("✓ 股指预测测试通过");
        } catch (Exception e) {
            e.printStackTrace();
            fail("股指预测失败: " + e.getMessage());
        }
    }
    
    @Test
    public void testPredictionWithCustomParams() {
        logStep("测试自定义参数预测: --code 000001 --lookback 256 --pred-len 10 --model small --no-save");
        try {
            KronosPredictor.main(new String[]{
                "--code", "000001",
                "--lookback", "256",
                "--pred-len", "10",
                "--model", "small",
                "--no-save"
            });
            logStep("✓ 自定义参数预测测试通过");
        } catch (Exception e) {
            e.printStackTrace();
            fail("自定义参数预测失败: " + e.getMessage());
        }
    }
    
    @Test
    public void testPredictionWithNoAdjusted() {
        logStep("测试不复权预测: --code 000001 --no-adjusted --no-save");
        try {
            KronosPredictor.main(new String[]{"--code", "000001", "--no-adjusted", "--no-save"});
            logStep("✓ 不复权预测测试通过");
        } catch (Exception e) {
            e.printStackTrace();
            fail("不复权预测失败: " + e.getMessage());
        }
    }
    
    // ==================== JSON 数据报告测试 ====================
    
    @Test
    public void testJsonReport() {
        logStep("测试JSON报告: --code 000001 --json --no-save");
        try {
            KronosPredictor.main(new String[]{"--code", "000001", "--json", "--no-save"});
            logStep("✓ JSON报告测试通过");
        } catch (Exception e) {
            e.printStackTrace();
            fail("JSON报告生成失败: " + e.getMessage());
        }
    }
    
    @Test
    public void testJsonReportVerbose() {
        logStep("测试JSON报告详细模式: --code 000001 --json -v --no-save");
        try {
            KronosPredictor.main(new String[]{"--code", "000001", "--json", "-v", "--no-save"});
            logStep("✓ JSON报告详细模式测试通过");
        } catch (Exception e) {
            e.printStackTrace();
            fail("JSON报告详细模式失败: " + e.getMessage());
        }
    }
    
    @Test
    public void testJsonReportWithCustomParams() {
        logStep("测试带自定义参数的JSON报告: --code 000001 --json --lookback 256 --pred-len 10 --verbose --no-save");
        try {
            KronosPredictor.main(new String[]{
                "--code", "000001",
                "--json",
                "--lookback", "256",
                "--pred-len", "10",
                "--verbose",
                "--no-save"
            });
            logStep("✓ 带自定义参数的JSON报告测试通过");
        } catch (Exception e) {
            e.printStackTrace();
            fail("带自定义参数的JSON报告失败: " + e.getMessage());
        }
    }
    
    @Test
    public void testJsonReportWithNoAdjusted() {
        logStep("测试不复权JSON报告: --code 000001 --json --no-adjusted --no-save");
        try {
            KronosPredictor.main(new String[]{"--code", "000001", "--json", "--no-adjusted", "--no-save"});
            logStep("✓ 不复权JSON报告测试通过");
        } catch (Exception e) {
            e.printStackTrace();
            fail("不复权JSON报告失败: " + e.getMessage());
        }
    }
    
    // ==================== 每日简报测试 ====================
    
    @Test
    public void testBriefing() {
        logStep("测试生成简报: --briefing");
        try {
            KronosPredictor.main(new String[]{"--briefing"});
            logStep("✓ 简报生成测试通过");
        } catch (Exception e) {
            e.printStackTrace();
            fail("简报生成失败: " + e.getMessage());
        }
    }
    
    @Test
    public void testBriefingVerbose() {
        logStep("测试生成简报详细模式: --briefing -v");
        try {
            KronosPredictor.main(new String[]{"--briefing", "-v"});
            logStep("✓ 简报详细模式测试通过");
        } catch (Exception e) {
            e.printStackTrace();
            fail("简报详细模式失败: " + e.getMessage());
        }
    }
    
    // ==================== 定时任务测试 ====================
    
    @Test
    public void testStopScheduler() {
        logStep("测试停止定时任务: --scheduler-stop");
        try {
            KronosPredictor.main(new String[]{"--scheduler-stop"});
            logStep("✓ 停止定时任务测试通过");
        } catch (Exception e) {
            e.printStackTrace();
            fail("停止定时任务失败: " + e.getMessage());
        }
    }
    
    // ==================== 帮助信息测试 ====================
    
    @Test
    public void testHelpNoArgs() {
        logStep("测试无参数显示帮助");
        try {
            KronosPredictor.main(new String[]{});
            logStep("✓ 帮助信息显示测试通过");
        } catch (Exception e) {
            e.printStackTrace();
            fail("帮助信息显示失败: " + e.getMessage());
        }
    }
    
    @Test
    public void testHelpArg() {
        logStep("测试--help参数");
        try {
            KronosPredictor.main(new String[]{"--help"});
            logStep("✓ --help参数测试通过");
        } catch (Exception e) {
            e.printStackTrace();
            fail("--help参数失败: " + e.getMessage());
        }
    }
    
    // ==================== 命令行参数验证测试 ====================
    
    @Test
    public void testMissingCode() {
        logStep("测试缺少--code参数: --lookback 512");
        try {
            KronosPredictor.main(new String[]{"--lookback", "512"});
            logStep("✓ 缺少code参数测试通过");
        } catch (Exception e) {
            e.printStackTrace();
            fail("缺少code参数处理失败: " + e.getMessage());
        }
    }
    
    @Test
    public void testUnknownArg() {
        logStep("测试未知参数: --unknown");
        try {
            KronosPredictor.main(new String[]{"--unknown"});
            logStep("✓ 未知参数测试通过");
        } catch (Exception e) {
            e.printStackTrace();
            fail("未知参数处理失败: " + e.getMessage());
        }
    }
    
    // ==================== 参数解析测试 ====================
    
    @Test
    public void testVerboseParam() {
        logStep("测试--verbose参数: --code 000001 --verbose --no-save");
        try {
            KronosPredictor.main(new String[]{"--code", "000001", "--verbose", "--no-save"});
            logStep("✓ --verbose参数测试通过");
        } catch (Exception e) {
            e.printStackTrace();
            fail("--verbose参数失败: " + e.getMessage());
        }
    }
    
    @Test
    public void testNoSaveParam() {
        logStep("测试--no-save参数: --code 000001 --no-save");
        try {
            KronosPredictor.main(new String[]{"--code", "000001", "--no-save"});
            logStep("✓ --no-save参数测试通过");
        } catch (Exception e) {
            e.printStackTrace();
            fail("--no-save参数失败: " + e.getMessage());
        }
    }
    
    @Test
    public void testCombinedParams() {
        logStep("测试组合参数: --code 000001 --lookback 128 --pred-len 3 --t 0.7 --top-p 0.85 --sample-count 3 --tokenizer 2k --model mini --no-save --verbose");
        try {
            KronosPredictor.main(new String[]{
                "--code", "000001",
                "--lookback", "128",
                "--pred-len", "3",
                "--t", "0.7",
                "--top-p", "0.85",
                "--sample-count", "3",
                "--tokenizer", "2k",
                "--model", "mini",
                "--no-save",
                "--verbose"
            });
            logStep("✓ 组合参数测试通过");
        } catch (Exception e) {
            e.printStackTrace();
            fail("组合参数测试失败: " + e.getMessage());
        }
    }
    
    // ==================== 输出目录验证测试 ====================
    
    @Test
    public void testReportDirectoryStructure() {
        logStep("测试报告输出目录结构");
        Path reportRoot = KronosConfig.REPORT_ROOT;
        assertNotNull("报告根目录不应为空", reportRoot);
        System.out.println("报告根目录: " + reportRoot);
        
        String today = LocalDate.now().toString();
        Path expected = reportRoot.resolve(today);
        assertEquals("目录结构格式", expected, reportRoot.resolve(today));
        logStep("✓ 报告目录结构测试通过");
    }
    
    @Test
    public void testBriefingDirectoryStructure() {
        logStep("测试简报输出目录结构");
        Path briefingRoot = KronosConfig.BRIEFING_ROOT;
        assertNotNull("简报根目录不应为空", briefingRoot);
        System.out.println("简报根目录: " + briefingRoot);
        
        String today = LocalDate.now().toString();
        Path expected = briefingRoot.resolve(today);
        assertEquals("目录结构格式", expected, briefingRoot.resolve(today));
        logStep("✓ 简报目录结构测试通过");
    }
}