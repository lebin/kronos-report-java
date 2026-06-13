/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.Test;

import cn.tsquant.invest.util.kronos.data.DataService;
import cn.tsquant.invest.util.kronos.data.DataService;
import cn.tsquant.invest.util.kronos.data.bo.FuturesInfo;
import cn.tsquant.invest.util.kronos.data.bo.KLine;
import cn.tsquant.invest.util.kronos.utils.CodeUtils;
import cn.tsquant.invest.util.kronos.utils.TradeDateUtils;

/**
 * Kronos-Report 单元测试类. <br/>
 * 
 * 测试数据加载、代码处理、日期工具等核心功能
 * 
 * <br/>
 * Date: 2026/06/10<br/>
 * @author liebin.zheng
 */
public class KronosTest {
	
    /**
     * 测试日期工具类
     */
    @Test
    public void testDateUtils() {
        LocalDate date = TradeDateUtils.parseDate("20260610");
        assertEquals("2026-06-10", TradeDateUtils.formatDate(date));
        assertEquals("20260610", TradeDateUtils.formatYyyyMmDd(date));
        
        LocalDateTime klineTime = TradeDateUtils.toKlineDateTime(date);
        assertEquals(15, klineTime.getHour());
        assertEquals(15, klineTime.getMinute());
        
        LocalDateTime now = LocalDateTime.of(2026, 6, 10, 15, 30);
        assertTrue(TradeDateUtils.isAfterClose(now));
        
        LocalDateTime before = LocalDateTime.of(2026, 6, 10, 14, 0);
        assertFalse(TradeDateUtils.isAfterClose(before));
    }
    
    /**
     * 测试代码处理工具类
     */
    @Test
    public void testCodeUtils() {
        // 股票代码补零
        assertEquals("000001", CodeUtils.formatStockCode("1"));
        assertEquals("000001", CodeUtils.formatStockCode("000001"));
        assertEquals("600519", CodeUtils.formatStockCode("600519"));
        
        // 期货代码大小写修正
        assertEquals("rb2505", CodeUtils.normalizeFuturesCase("RB2505", "shfe"));
        assertEquals("RB2505", CodeUtils.normalizeFuturesCase("rb2505", "cffex"));
        
        // 期货代码解析
        var parsed = CodeUtils.parseFuturesCode("rb2505", "shfe");
        assertEquals("rb", parsed.variety);
        assertEquals("rb05", parsed.shortCode);
        
        // 期货指数合约判断
        assertTrue(CodeUtils.isFuturesIndexCode("RB00"));
        assertFalse(CodeUtils.isFuturesIndexCode("RB2505"));
    }
    
    /**
     * 测试名称映射
     */
    @Test
    public void testMappings() {
        // 注意：需要实际的映射文件存在
        String stockName = DataService.getInstance().getStockName("000001");
        // 如果文件不存在，返回null
        System.out.println("股票名称: " + stockName);
        
        String fundName = DataService.getInstance().getFundName("159001");
        System.out.println("基金名称: " + fundName);
        
        String indexName = DataService.getInstance().getIndexName("zs_000001");
        System.out.println("指数名称: " + indexName);
        
        FuturesInfo futuresInfo = DataService.getInstance().getFuturesInfoByVariety("rb");
        if (futuresInfo != null) {
            System.out.println("期货信息: " + futuresInfo.name + ", " + futuresInfo.exchange);
        }
        
        String stockName2 = DataService.getInstance().getNameByCode("000001");
        // 如果文件不存在，返回null
        System.out.println("股票名称: " + stockName2);
        String fundName2 = DataService.getInstance().getNameByCode("159001");
        System.out.println("基金名称: " + fundName2);
        String indexName2 = DataService.getInstance().getNameByCode("zs_000001");
        System.out.println("指数名称: " + indexName2);
        String futuresName2 = DataService.getInstance().getNameByCode("jm09");
        System.out.println("期货信息: " + futuresName2);
    }
    
    /**
     * 测试数据加载
     */
    @Test
    public void testDataLoading() throws Exception {
        // 测试股票数据加载
        List<KLine> stockKlines = DataService.getInstance().getKlines(
            "000001", LocalDate.of(2025, 1, 1), LocalDate.now(), false);
        System.out.println("股票K线数量: " + stockKlines.size());
        if (!stockKlines.isEmpty()) {
            KLine last = stockKlines.get(stockKlines.size() - 1);
            System.out.println("最新K线: " + last.dateTime + ", 收盘: " + last.close);
        }
        
        // 测试指数数据加载
        List<KLine> indexKlines = DataService.getInstance().getKlines(
            "zs_000001", LocalDate.of(2025, 1, 1), LocalDate.now(), false);
        System.out.println("指数K线数量: " + indexKlines.size());
    }
    
    /**
     * 测试最后交易日数据加载
     */
    @Test
    public void testLastDayData() throws Exception {
        DataService loader = DataService.getInstance();
        
        // 获取热门股票
        List<Map<String, String>> hotStocks = loader.getHotStocks(5);
        System.out.println("热门股票TOP5:");
        for (Map<String, String> stock : hotStocks) {
            System.out.println("  " + stock.get("name") + "(" + stock.get("code") + 
                ") - 成交额: " + stock.get("amount") + ", 涨幅: " + stock.get("changePct") + "%");
        }
        
        // 获取指定代码数据
        var data = loader.getInstrumentLastDayData("000001");
        System.out.println("000001最后交易日数据: " + data);
    }
    
    /**
     * 测试品种识别
     */
    @Test
    public void testIdentifyAsset() throws Exception {
        var stockInfo = DataService.getInstance().identifyAsset("000001");
        assertEquals("stock", stockInfo.type);
        
        var indexInfo = DataService.getInstance().identifyAsset("zs_000001");
        assertEquals("index", indexInfo.type);
        
        // 注意：需要期货品种存在
        try {
            var futuresInfo = DataService.getInstance().identifyAsset("rb2505");
            assertEquals("futures", futuresInfo.type);
        } catch (Exception e) {
            System.out.println("期货识别失败（可能品种不存在）: " + e.getMessage());
        }
    }
}