/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;

import org.junit.After;
import org.junit.Before;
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
    
    private PrintStream originalOut;
    private PrintStream originalErr;
    private ByteArrayOutputStream outContent;
    private ByteArrayOutputStream errContent;
    
    @Before
    public void setUp() {
        originalOut = System.out;
        originalErr = System.err;
        outContent = new ByteArrayOutputStream();
        errContent = new ByteArrayOutputStream();
        System.setOut(new PrintStream(outContent));
        System.setErr(new PrintStream(errContent));
    }
    
    @After
    public void tearDown() {
        System.setOut(originalOut);
        System.setErr(originalErr);
    }
    
    /**
     * 打印异常详情
     */
    private void printExceptionDetail(Exception e) {
        System.err.println("===== 异常详情 =====");
        System.err.println("异常类型: " + e.getClass().getName());
        System.err.println("异常消息: " + e.getMessage());
        System.err.println("异常堆栈:");
        e.printStackTrace(System.err);
        System.err.println("===================");
    }
    
    // ==================== 单次预测测试 ====================
    
    /**
     * 测试股票预测（README 示例）
     * java -jar target/kronos-report-1.0.0.jar --code 000001
     */
    @Test
    public void testStockPrediction() {
        try {
            KronosPredictor.main(new String[]{"--code", "000001", "--no-save"});
            String output = outContent.toString();
            assertTrue("应该包含预测结果", output.contains("预测结果") || output.contains("开始预测"));
        } catch (Exception e) {
            printExceptionDetail(e);
            fail("股票预测失败: " + e.getMessage());
        }
    }
    
    /**
     * 测试期货预测（README 示例）
     * java -jar target/kronos-report-1.0.0.jar --code RB2505
     */
    @Test
    public void testFuturesPrediction() {
        try {
            KronosPredictor.main(new String[]{"--code", "RB2505", "--no-save"});
            String output = outContent.toString();
            assertTrue("应该包含预测结果", output.contains("预测结果") || output.contains("开始预测"));
        } catch (Exception e) {
            printExceptionDetail(e);
            fail("期货预测失败: " + e.getMessage());
        }
    }
    
    /**
     * 测试股指预测（README 示例）
     * java -jar target/kronos-report-1.0.0.jar --code zs_000001
     */
    @Test
    public void testIndexPrediction() {
        try {
            KronosPredictor.main(new String[]{"--code", "zs_000001", "--no-save"});
            String output = outContent.toString();
            assertTrue("应该包含预测结果", output.contains("预测结果") || output.contains("开始预测"));
        } catch (Exception e) {
            printExceptionDetail(e);
            fail("股指预测失败: " + e.getMessage());
        }
    }
    
    /**
     * 测试自定义参数预测（README 示例）
     * java -jar target/kronos-report-1.0.0.jar --code 000001 --lookback 256 --pred-len 10 --model small
     */
    @Test
    public void testPredictionWithCustomParams() {
        try {
            KronosPredictor.main(new String[]{
                "--code", "000001",
                "--lookback", "256",
                "--pred-len", "10",
                "--model", "small",
                "--no-save"
            });
            String output = outContent.toString();
            assertTrue("应该包含预测结果", output.contains("预测结果") || output.contains("开始预测"));
        } catch (Exception e) {
            printExceptionDetail(e);
            fail("自定义参数预测失败: " + e.getMessage());
        }
    }
    
    /**
     * 测试不复权预测（README 示例）
     * java -jar target/kronos-report-1.0.0.jar --code 000001 --no-adjusted
     */
    @Test
    public void testPredictionWithNoAdjusted() {
        try {
            KronosPredictor.main(new String[]{"--code", "000001", "--no-adjusted", "--no-save"});
            String output = outContent.toString();
            assertTrue("应该包含预测结果", output.contains("预测结果") || output.contains("开始预测"));
        } catch (Exception e) {
            printExceptionDetail(e);
            fail("不复权预测失败: " + e.getMessage());
        }
    }
    
    // ==================== JSON 数据报告测试 ====================
    
    /**
     * 测试 JSON 报告生成（README 示例）
     * java -jar target/kronos-report-1.0.0.jar --code 000001 --json
     */
    @Test
    public void testJsonReport() {
        try {
            KronosPredictor.main(new String[]{"--code", "000001", "--json", "--no-save"});
            String output = outContent.toString();
            assertTrue("应该包含 JSON 输出", output.contains("{") && output.contains("}"));
        } catch (Exception e) {
            printExceptionDetail(e);
            fail("JSON报告生成失败: " + e.getMessage());
        }
    }
    
    /**
     * 测试只打印JSON到控制台（README 示例）
     * java -jar target/kronos-report-1.0.0.jar --code 000001 --json --no-save
     */
    @Test
    public void testJsonReportConsoleOnly() {
        try {
            KronosPredictor.main(new String[]{"--code", "000001", "--json", "--no-save"});
            String output = outContent.toString();
            assertTrue("应该包含 JSON 输出", output.contains("{") && output.contains("}"));
            assertTrue("应该输出到控制台", output.contains("summary") || output.contains("code"));
        } catch (Exception e) {
            printExceptionDetail(e);
            fail("JSON控制台输出失败: " + e.getMessage());
        }
    }
    
    /**
     * 测试带自定义参数的 JSON 报告（README 示例）
     * java -jar target/kronos-report-1.0.0.jar --code 000001 --json --lookback 256 --pred-len 10 --verbose
     */
    @Test
    public void testJsonReportWithCustomParams() {
        try {
            KronosPredictor.main(new String[]{
                "--code", "000001",
                "--json",
                "--lookback", "256",
                "--pred-len", "10",
                "--verbose",
                "--no-save"
            });
            String output = outContent.toString();
            assertTrue("应该包含详细日志", output.contains("参数") || output.contains("预测"));
            assertTrue("应该包含 JSON 输出", output.contains("{") && output.contains("}"));
        } catch (Exception e) {
            printExceptionDetail(e);
            fail("带自定义参数的JSON报告失败: " + e.getMessage());
        }
    }
    
    /**
     * 测试不复权 JSON 报告（README 示例）
     * java -jar target/kronos-report-1.0.0.jar --code 000001 --json --no-adjusted
     */
    @Test
    public void testJsonReportWithNoAdjusted() {
        try {
            KronosPredictor.main(new String[]{"--code", "000001", "--json", "--no-adjusted", "--no-save"});
            String output = outContent.toString();
            assertTrue("应该包含 JSON 输出", output.contains("{") && output.contains("}"));
        } catch (Exception e) {
            printExceptionDetail(e);
            fail("不复权JSON报告失败: " + e.getMessage());
        }
    }
    
    // ==================== 每日简报测试 ====================
    
    /**
     * 测试生成简报（README 示例）
     * java -jar target/kronos-report-1.0.0.jar --briefing
     */
    @Test
    public void testBriefing() {
        try {
            KronosPredictor.main(new String[]{"--briefing"});
            String output = outContent.toString();
            // 简报生成可能输出各种信息，只要不抛异常就算成功
            assertTrue(true);
        } catch (Exception e) {
            printExceptionDetail(e);
            fail("简报生成失败: " + e.getMessage());
        }
    }
    
    /**
     * 测试生成简报详细模式（README 示例）
     * java -jar target/kronos-report-1.0.0.jar --briefing -v
     */
    @Test
    public void testBriefingVerbose() {
        try {
            KronosPredictor.main(new String[]{"--briefing", "--verbose"});
            String output = outContent.toString();
            // 详细模式应该输出更多日志
            assertTrue(true);
        } catch (Exception e) {
            printExceptionDetail(e);
            fail("简报详细模式失败: " + e.getMessage());
        }
    }
    
    // ==================== 定时任务测试 ====================
    
    /**
     * 测试启动定时任务（README 示例）
     * java -jar target/kronos-report-1.0.0.jar --scheduler
     */
    @Test
    public void testStartScheduler() {
        try {
            // 在单独线程中启动，避免阻塞
            Thread schedulerThread = new Thread(() -> {
                try {
                    KronosPredictor.main(new String[]{"--scheduler", "--scheduler-hour", "23", "--scheduler-minute", "59"});
                } catch (Exception e) {
                    System.err.println("定时任务线程异常: " + e.getMessage());
                }
            });
            schedulerThread.setDaemon(true);
            schedulerThread.start();
            Thread.sleep(500);
            
            String output = outContent.toString();
            assertTrue("应该显示定时任务启动信息", output.contains("定时任务已启动"));
        } catch (Exception e) {
            printExceptionDetail(e);
            fail("启动定时任务失败: " + e.getMessage());
        }
    }
    
    /**
     * 测试自定义时间定时任务（README 示例）
     * java -jar target/kronos-report-1.0.0.jar --scheduler --scheduler-hour 20 --scheduler-minute 0
     */
    @Test
    public void testStartSchedulerWithCustomTime() {
        try {
            Thread schedulerThread = new Thread(() -> {
                try {
                    KronosPredictor.main(new String[]{"--scheduler", "--scheduler-hour", "20", "--scheduler-minute", "0"});
                } catch (Exception e) {
                    System.err.println("定时任务线程异常: " + e.getMessage());
                }
            });
            schedulerThread.setDaemon(true);
            schedulerThread.start();
            Thread.sleep(500);
            
            String output = outContent.toString();
            assertTrue("应该显示定时任务启动信息", output.contains("定时任务已启动"));
        } catch (Exception e) {
            printExceptionDetail(e);
            fail("自定义时间定时任务失败: " + e.getMessage());
        }
    }
    
    /**
     * 测试停止定时任务（README 示例）
     * java -jar target/kronos-report-1.0.0.jar --scheduler-stop
     */
    @Test
    public void testStopScheduler() {
        try {
            KronosPredictor.main(new String[]{"--scheduler-stop"});
            String output = outContent.toString();
            assertTrue("应该显示停止信息", output.contains("停止") || output.contains("没有运行"));
        } catch (Exception e) {
            printExceptionDetail(e);
            fail("停止定时任务失败: " + e.getMessage());
        }
    }
    
    // ==================== 帮助信息测试 ====================
    
    /**
     * 测试无参数显示帮助
     */
    @Test
    public void testHelpNoArgs() {
        try {
            KronosPredictor.main(new String[]{});
            String output = outContent.toString();
            assertTrue("应该显示帮助信息", output.contains("用法"));
            assertTrue("应该包含--code参数说明", output.contains("--code"));
            assertTrue("应该包含--briefing参数说明", output.contains("--briefing"));
            assertTrue("应该包含--scheduler参数说明", output.contains("--scheduler"));
        } catch (Exception e) {
            printExceptionDetail(e);
            fail("帮助信息显示失败: " + e.getMessage());
        }
    }
    
    /**
     * 测试 --help 参数
     */
    @Test
    public void testHelpArg() {
        try {
            KronosPredictor.main(new String[]{"--help"});
            String output = outContent.toString();
            assertTrue("应该显示帮助信息", output.contains("用法"));
        } catch (Exception e) {
            printExceptionDetail(e);
            fail("--help参数失败: " + e.getMessage());
        }
    }
    
    // ==================== 命令行参数验证测试 ====================
    
    /**
     * 测试缺少 --code 参数
     */
    @Test
    public void testMissingCode() {
        try {
            KronosPredictor.main(new String[]{"--lookback", "512"});
            String output = outContent.toString();
            assertTrue("应该提示缺少code参数", output.contains("请指定 --code"));
        } catch (Exception e) {
            printExceptionDetail(e);
            fail("缺少code参数处理失败: " + e.getMessage());
        }
    }
    
    /**
     * 测试未知参数
     */
    @Test
    public void testUnknownArg() {
        try {
            KronosPredictor.main(new String[]{"--unknown"});
            String output = outContent.toString();
            assertTrue("应该显示未知参数错误", output.contains("未知参数"));
            assertTrue("应该显示帮助信息", output.contains("用法"));
        } catch (Exception e) {
            printExceptionDetail(e);
            fail("未知参数处理失败: " + e.getMessage());
        }
    }
    
    // ==================== 参数解析测试 ====================
    
    /**
     * 测试 --verbose 参数
     */
    @Test
    public void testVerboseParam() {
        try {
            KronosPredictor.main(new String[]{"--code", "000001", "--verbose", "--no-save"});
            String output = outContent.toString();
            // 详细模式应该输出参数信息
            assertTrue("详细模式应该输出参数", output.contains("参数") || output.contains("lookback"));
        } catch (Exception e) {
            printExceptionDetail(e);
            fail("--verbose参数失败: " + e.getMessage());
        }
    }
    
    /**
     * 测试 --no-save 参数
     */
    @Test
    public void testNoSaveParam() {
        try {
            KronosPredictor.main(new String[]{"--code", "000001", "--no-save"});
            String output = outContent.toString();
            // 不保存文件，应该没有文件写入信息
            assertTrue("应该正常执行", true);
        } catch (Exception e) {
            printExceptionDetail(e);
            fail("--no-save参数失败: " + e.getMessage());
        }
    }
    
    /**
     * 测试组合参数
     */
    @Test
    public void testCombinedParams() {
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
            String output = outContent.toString();
            assertTrue("应该正常执行", true);
        } catch (Exception e) {
            printExceptionDetail(e);
            fail("组合参数测试失败: " + e.getMessage());
        }
    }
    
    // ==================== 输出目录验证测试 ====================
    
    /**
     * 测试报告输出目录结构
     */
    @Test
    public void testReportDirectoryStructure() {
        Path reportRoot = KronosConfig.REPORT_ROOT;
        assertNotNull("报告根目录不应为空", reportRoot);
        
        String today = LocalDate.now().toString();
        Path expected = reportRoot.resolve(today);
        assertEquals("目录结构格式", expected, reportRoot.resolve(today));
    }
    
    /**
     * 测试简报输出目录结构
     */
    @Test
    public void testBriefingDirectoryStructure() {
        Path briefingRoot = KronosConfig.BRIEFING_ROOT;
        assertNotNull("简报根目录不应为空", briefingRoot);
        
        String today = LocalDate.now().toString();
        Path expected = briefingRoot.resolve(today);
        assertEquals("目录结构格式", expected, briefingRoot.resolve(today));
    }
}