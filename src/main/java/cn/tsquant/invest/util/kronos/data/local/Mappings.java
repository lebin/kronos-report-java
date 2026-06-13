/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.data.local;

import java.io.IOException;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantReadWriteLock;

import com.opencsv.exceptions.CsvException;

import cn.tsquant.invest.util.kronos.config.KronosConfig;
import cn.tsquant.invest.util.kronos.data.bo.FuturesInfo;
import cn.tsquant.invest.util.kronos.utils.CodeUtils;
import cn.tsquant.invest.util.kronos.utils.CsvLoader;

/**
 * 名称映射类. <br/>
 * 
 * 提供股票、基金、期货、指数的名称映射功能
 * 支持从本地CSV文件加载，支持热重载
 * 线程安全（读写锁）
 * 
 * <br/>
 * Date: 2026/06/10<br/>
 * @author liebin.zheng
 */
class Mappings {
    
    private static Map<String, String> stockNameMap;
    private static Map<String, String> fundNameMap;
    private static Map<String, FuturesInfo> futuresVarietyMap;
    private static Map<String, String> indexNameMap;
    
    // 读写锁，支持并发读取
    private static final ReentrantReadWriteLock stockLock = new ReentrantReadWriteLock();
    private static final ReentrantReadWriteLock fundLock = new ReentrantReadWriteLock();
    private static final ReentrantReadWriteLock futuresLock = new ReentrantReadWriteLock();
    private static final ReentrantReadWriteLock indexLock = new ReentrantReadWriteLock();
    
    private Mappings() {}
    
    // ==================== 股票名称映射 ====================
    
    /**
     * 获取股票名称映射
     * 
     * @return 股票代码到名称的映射
     */
    public static Map<String, String> getStockNameMap() {
        stockLock.readLock().lock();
        try {
            if (stockNameMap == null) {
                stockLock.readLock().unlock();
                stockLock.writeLock().lock();
                try {
                    if (stockNameMap == null) {
                        stockNameMap = loadStockMapping();
                    }
                } finally {
                    stockLock.writeLock().unlock();
                    stockLock.readLock().lock();
                }
            }
            return stockNameMap;
        } finally {
            stockLock.readLock().unlock();
        }
    }
    
    /**
     * 获取股票名称
     * 
     * @param code 股票代码
     * @return 股票名称，不存在时返回null
     */
    public static String getStockName(String code) {
        String formattedCode = CodeUtils.formatStockCode(code);
        return getStockNameMap().get(formattedCode);
    }
    
    /**
     * 加载股票名称映射
     */
    private static Map<String, String> loadStockMapping() {
        return loadCsvToMap(KronosConfig.STOCK_CODES_FILE, "证券代码", "证券名称");
    }
    
    // ==================== 基金名称映射 ====================
    
    /**
     * 获取基金名称映射
     * 
     * @return 基金代码到名称的映射
     */
    public static Map<String, String> getFundNameMap() {
        fundLock.readLock().lock();
        try {
            if (fundNameMap == null) {
                fundLock.readLock().unlock();
                fundLock.writeLock().lock();
                try {
                    if (fundNameMap == null) {
                        fundNameMap = loadFundMapping();
                    }
                } finally {
                    fundLock.writeLock().unlock();
                    fundLock.readLock().lock();
                }
            }
            return fundNameMap;
        } finally {
            fundLock.readLock().unlock();
        }
    }
    
    /**
     * 获取基金名称
     * 
     * @param code 基金代码
     * @return 基金名称，不存在时返回null
     */
    public static String getFundName(String code) {
        String formattedCode = CodeUtils.formatStockCode(code);
        return getFundNameMap().get(formattedCode);
    }
    
    /**
     * 加载基金名称映射
     */
    private static Map<String, String> loadFundMapping() {
        return loadCsvToMap(KronosConfig.FUND_CODES_FILE, "证券代码", "证券名称");
    }
    
    // ==================== 期货品种映射 ====================
    
    /**
     * 获取期货品种映射
     * 
     * @return 品种代码到期货信息的映射
     */
    public static Map<String, FuturesInfo> getFuturesVarietyMap() {
        futuresLock.readLock().lock();
        try {
            if (futuresVarietyMap == null) {
                futuresLock.readLock().unlock();
                futuresLock.writeLock().lock();
                try {
                    if (futuresVarietyMap == null) {
                        futuresVarietyMap = loadFuturesMapping();
                    }
                } finally {
                    futuresLock.writeLock().unlock();
                    futuresLock.readLock().lock();
                }
            }
            return futuresVarietyMap;
        } finally {
            futuresLock.readLock().unlock();
        }
    }
    
    /**
     * 根据品种代码获取期货信息
     * 
     * @param variety 品种代码
     * @return 期货信息，不存在时返回null
     */
    public static FuturesInfo getFuturesInfoByVariety(String variety) {
        if (variety == null) return null;
        return getFuturesVarietyMap().get(variety.toLowerCase());
    }
    
    /**
     * 根据品种代码获取期货名称
     * 
     * @param variety 品种代码
     * @return 期货名称，不存在时返回null
     */
    public static String getFuturesNameByVariety(String variety) {
        FuturesInfo info = getFuturesInfoByVariety(variety);
        return info != null ? info.name : null;
    }
    
    /**
     * 根据品种代码获取期货交易所
     * 
     * @param variety 品种代码
     * @return 交易所代码，不存在时返回null
     */
    public static String getFuturesExchangeByVariety(String variety) {
        FuturesInfo info = getFuturesInfoByVariety(variety);
        return info != null ? info.exchange : null;
    }
    
    /**
     * 加载期货品种映射
     */
    private static Map<String, FuturesInfo> loadFuturesMapping() {
        Map<String, FuturesInfo> map = new HashMap<>();
        if (!Files.exists(KronosConfig.FUTURE_CODES_FILE)) {
            return map;
        }
        try {
            var dataMap = CsvLoader.readCsvAsStringMap(KronosConfig.FUTURE_CODES_FILE);
            List<String> names = dataMap.get("品种名称");
            List<String> codes = dataMap.get("品种代码");
            List<String> exchanges = dataMap.get("交易所代码");
            if (names != null && codes != null && exchanges != null) {
                for (int i = 0; i < codes.size(); i++) {
                    String code = codes.get(i).toLowerCase();
                    String name = names.get(i);
                    String exchange = exchanges.get(i).toLowerCase();
                    map.put(code, new FuturesInfo(name, exchange, code));
                }
            }
        } catch (IOException | CsvException e) {
            System.err.println("加载期货映射失败: " + e.getMessage());
        }
        return map;
    }
    
    // ==================== 指数名称映射 ====================
    
    /**
     * 获取指数名称映射
     * 
     * @return 指数代码到名称的映射
     */
    public static Map<String, String> getIndexNameMap() {
        indexLock.readLock().lock();
        try {
            if (indexNameMap == null) {
                indexLock.readLock().unlock();
                indexLock.writeLock().lock();
                try {
                    if (indexNameMap == null) {
                        indexNameMap = loadIndexMapping();
                    }
                } finally {
                    indexLock.writeLock().unlock();
                    indexLock.readLock().lock();
                }
            }
            return indexNameMap;
        } finally {
            indexLock.readLock().unlock();
        }
    }
    
    /**
     * 获取指数名称
     * 
     * @param code 指数代码
     * @return 指数名称，不存在时返回null
     */
    public static String getIndexName(String code) {
        return getIndexNameMap().get(code);
    }
    
    /**
     * 加载指数名称映射
     */
    private static Map<String, String> loadIndexMapping() {//﻿股指代码,股指名称
        return loadCsvToMap(KronosConfig.INDEX_CODES_FILE, "﻿股指代码", "股指名称");
    }
    
    // ==================== 通用CSV加载 ====================
    
    /**
     * 加载CSV文件到映射
     * 
     * @param filePath CSV文件路径
     * @param keyCol 键列名
     * @param valueCol 值列名
     * @return 键值映射
     */
    private static Map<String, String> loadCsvToMap(java.nio.file.Path filePath, String keyCol, String valueCol) {
        Map<String, String> map = new HashMap<>();
        if (!Files.exists(filePath)) {
            return map;
        }
        try {
        	Map<String, List<String>> dataMap = CsvLoader.readCsvAsStringMap(filePath);
            List<String> keys = dataMap.get(keyCol);
            List<String> values = dataMap.get(valueCol);
            if (keys != null && values != null) {
                for (int i = 0; i < keys.size() && i < values.size(); i++) {
                    String key = keys.get(i).trim();
                    String value = values.get(i).trim();
                    if (!key.isEmpty() && !value.isEmpty()) {
                        map.put(key, value);
                    }
                }
            }
        } catch (IOException | CsvException e) {
            System.err.println("加载CSV失败: " + filePath + " - " + e.getMessage());
        }
        return map;
    }
    
    // ==================== 重载功能 ====================
    
    /**
     * 重载所有映射
     */
    public static void reloadAll() {
        stockLock.writeLock().lock();
        try {
            stockNameMap = null;
        } finally {
            stockLock.writeLock().unlock();
        }
        
        fundLock.writeLock().lock();
        try {
            fundNameMap = null;
        } finally {
            fundLock.writeLock().unlock();
        }
        
        futuresLock.writeLock().lock();
        try {
            futuresVarietyMap = null;
        } finally {
            futuresLock.writeLock().unlock();
        }
        
        indexLock.writeLock().lock();
        try {
            indexNameMap = null;
        } finally {
            indexLock.writeLock().unlock();
        }
        
        System.out.println("所有映射已重载");
    }
    
    /**
     * 重载股票映射
     */
    public static void reloadStockMapping() {
        stockLock.writeLock().lock();
        try {
            stockNameMap = loadStockMapping();
        } finally {
            stockLock.writeLock().unlock();
        }
    }
    
    /**
     * 重载基金映射
     */
    public static void reloadFundMapping() {
        fundLock.writeLock().lock();
        try {
            fundNameMap = loadFundMapping();
        } finally {
            fundLock.writeLock().unlock();
        }
    }
    
    /**
     * 重载期货映射
     */
    public static void reloadFuturesMapping() {
        futuresLock.writeLock().lock();
        try {
            futuresVarietyMap = loadFuturesMapping();
        } finally {
            futuresLock.writeLock().unlock();
        }
    }
    
    /**
     * 重载指数映射
     */
    public static void reloadIndexMapping() {
        indexLock.writeLock().lock();
        try {
            indexNameMap = loadIndexMapping();
        } finally {
            indexLock.writeLock().unlock();
        }
    }
    
    // ==================== 预加载 ====================
    
    /**
     * 预加载所有映射
     */
    public static void preloadAll() {
        getStockNameMap();
        getFundNameMap();
        getFuturesVarietyMap();
        getIndexNameMap();
        System.out.println("所有映射预加载完成");
    }
   
}