/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.report;

import org.openqa.selenium.Dimension;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.concurrent.TimeUnit;

/**
 * 图片报告生成类. <br/>
 * 
 * 使用 Selenium + ChromeDriver 将 HTML 转换为 PNG 图片
 * 
 * <br/>
 * Date: 2026/06/10<br/>
 * @author liebin.zheng
 */
public class ImageReport {
    
    private static final Logger log = LoggerFactory.getLogger(ImageReport.class);
    private static final int DEFAULT_WIDTH = 1200;
    private static final int PAGE_LOAD_TIMEOUT = 30;
    
    private ImageReport() {}
    
    /**
     * 将HTML内容转换为PNG图片的Base64编码
     * 
     * @param htmlContent HTML内容
     * @return Base64编码的图片
     * @throws IOException IO异常
     */
    public static String htmlToBase64(String htmlContent) throws IOException {
        Path tempHtml = null;
        ChromeDriver driver = null;
        
        try {
            tempHtml = Files.createTempFile("kronos_report_", ".html");
            Files.writeString(tempHtml, htmlContent);
            
            driver = createChromeDriver();
            driver.get("file://" + tempHtml.toAbsolutePath().toString());
            driver.manage().timeouts().pageLoadTimeout(PAGE_LOAD_TIMEOUT, TimeUnit.SECONDS);
            Thread.sleep(500);
            
            long pageHeight = (long) driver.executeScript("return document.body.scrollHeight");
            driver.manage().window().setSize(new Dimension(DEFAULT_WIDTH, (int) pageHeight));
            Thread.sleep(200);
            
            byte[] screenshot = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
            return Base64.getEncoder().encodeToString(screenshot);
            
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("截图被中断", e);
        } catch (Exception e) {
            throw new IOException("HTML转图片失败: " + e.getMessage(), e);
        } finally {
            if (driver != null) {
                try { driver.quit(); } catch (Exception e) { log.warn("关闭ChromeDriver失败", e); }
            }
            if (tempHtml != null) {
                try { Files.deleteIfExists(tempHtml); } catch (Exception e) { log.warn("删除临时文件失败", e); }
            }
        }
    }
    
    /**
     * 将HTML文件转换为PNG图片
     * 
     * @param htmlPath HTML文件路径
     * @param outputPath 输出图片路径
     * @throws IOException IO异常
     */
    public static void htmlToPng(Path htmlPath, Path outputPath) throws IOException {
        ChromeDriver driver = null;
        
        try {
            if (!Files.exists(htmlPath)) {
                throw new IOException("HTML文件不存在: " + htmlPath);
            }
            
            driver = createChromeDriver();
            driver.get("file://" + htmlPath.toAbsolutePath().toString());
            driver.manage().timeouts().pageLoadTimeout(PAGE_LOAD_TIMEOUT, TimeUnit.SECONDS);
            Thread.sleep(500);
            
            long pageHeight = (long) driver.executeScript("return document.body.scrollHeight");
            driver.manage().window().setSize(new Dimension(DEFAULT_WIDTH, (int) pageHeight));
            Thread.sleep(200);
            
            byte[] screenshot = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
            Files.write(outputPath, screenshot);
            log.info("图片报告已生成: {}", outputPath);
            
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("截图被中断", e);
        } catch (Exception e) {
            throw new IOException("HTML转图片失败: " + e.getMessage(), e);
        } finally {
            if (driver != null) {
                try { driver.quit(); } catch (Exception e) { log.warn("关闭ChromeDriver失败", e); }
            }
        }
    }
    
    /**
     * 创建ChromeDriver实例
     * 
     * @return ChromeDriver实例
     */
    private static ChromeDriver createChromeDriver() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless");
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");
        options.addArguments("--disable-gpu");
        options.addArguments("--window-size=" + DEFAULT_WIDTH + ",1080");
        options.addArguments("--log-level=3");
        options.addArguments("--silent");
        return new ChromeDriver(options);
    }
}