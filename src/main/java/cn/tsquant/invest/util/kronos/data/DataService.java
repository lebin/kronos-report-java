/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.data;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import cn.tsquant.invest.util.kronos.config.KronosConfig;
import cn.tsquant.invest.util.kronos.data.bo.AssetInfo;
import cn.tsquant.invest.util.kronos.data.bo.FuturesInfo;
import cn.tsquant.invest.util.kronos.data.bo.KLine;

/**
 * 数据提供者接口. <br/>
 * 
 * 定义统一的数据访问接口，支持本地文件和HTTP网关两种实现
 * 
 * 提供品种识别、数据文件路径获取、本地K线数据加载等功能
 * 通过 DataProviderFactory 获取数据提供者，支持本地文件和HTTP网关两种模式
 * 
 * 
 * 
 * <br/>
 * Date: 2026/06/10<br/>
 * @author liebin.zheng
 */
public interface DataService {
    
    DataService instance = DataServiceFactory.getDataService();
    
    static DataService getInstance() {
    	return instance;
    }
	
    List<KLine> getKlines(String code, LocalDate startDate, LocalDate endDate, boolean adjustForward);

    /**
     * 获取节假日列表
     * 
     * @return 节假日列表（YYYYMMDD格式）
     */
    Set<String> getHolidays();
    
    // ==================== 名称映射 ====================
    /**
     * 获取股票名称
     */
    String getStockName(String code);
    /**
     * 获取基金名称
     */
    String getFundName(String code);
    /**
     * 获取指数名称
     */
    String getIndexName(String code);
    /**
     * 获取期货品种名称
     */
    String getFuturesNameByVariety(String variety);
    
    /**
     * 自动类型判断，获取股票、基金、指数或期货品种名称
     */
    String getNameByCode(String code);
    
    /**
     * 获取期货品种交易所
     */
    String getFuturesExchangeByVariety(String variety);
    
    /**
     * 根据品种代码获取期货信息
     * 
     * @param variety 品种代码
     * @return 期货信息，不存在时返回null
     */
    FuturesInfo getFuturesInfoByVariety(String variety);
    
    /**
     * 识别品种类型和交易所
     */
    default AssetInfo identifyAsset(String code) {
        // 指数
        if (code.startsWith("zs_")) {
            if (!code.matches("zs_\\d{6}")) {
                throw new IllegalArgumentException("指数代码格式错误: " + code);
            }
            return new AssetInfo("index", "idx", code);
        }
        
        // 期货
        if (code.matches(".*[A-Za-z].*")) {
            java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("([A-Za-z]+)(\\d{2,6})");
            java.util.regex.Matcher matcher = pattern.matcher(code);
            if (!matcher.matches()) {
                throw new IllegalArgumentException("期货代码格式错误: " + code);
            }
            String variety = matcher.group(1);
            FuturesInfo futuresInfo = getFuturesInfoByVariety(variety);
            if (futuresInfo == null) {
                throw new IllegalArgumentException("无法识别的期货品种: " + variety);
            }
            return new AssetInfo("futures", futuresInfo.exchange, futuresInfo.code);
        }
        
        // 纯数字股票/基金
        if (code.matches("\\d{6}")) {
            char first = code.charAt(0);
            if (KronosConfig.STOCK_PREFIX_TO_EXCHANGE.containsKey(first)) {
                return new AssetInfo("stock", KronosConfig.STOCK_PREFIX_TO_EXCHANGE.get(first), code);
            } else if (KronosConfig.FUND_PREFIX_TO_EXCHANGE.containsKey(first)) {
                return new AssetInfo("fund", KronosConfig.FUND_PREFIX_TO_EXCHANGE.get(first), code);
            }
        }
        throw new IllegalArgumentException("无法识别的代码: " + code);
    };
    
    // ==================== 最后交易日数据 ====================
    /**
     * 根据代码获取最后交易日数据
     * 
     * @param code 股票/基金/期货代码
     * @return 数据映射
     */
    Map<String, String> getInstrumentLastDayData(String code);
    /**
     * 根据代码和交易所获取最后交易日数据
     * 
     * @param code 股票/基金/期货代码
     * @param exchange 交易所
     * @return 数据映射
     */
    Map<String, String> getInstrumentLastDayData(String code, String exchange);
    /**
     * 批量获取多个代码的最后交易日数据
     * 
     * @param codes 代码列表
     * @return 代码到数据的映射
     */
    Map<String, Map<String, String>> getInstrumentLastDayDataBatch(List<String> codes);
    /**
     * 获取热门股票
     * 
     * @param topN 返回数量
     * @return 热门股票列表
     */
    List<Map<String, String>> getHotStocks(int topN);
    /**
     * 获取热门基金
     * 
     * @param topN 返回数量
     * @return 热门基金列表
     */
    List<Map<String, String>> getHotFunds(int topN);
    /**
     * 获取热门期货
     * 
     * @param topN 返回数量
     * @return 热门期货列表
     */
    List<Map<String, String>> getHotFutures(int topN);
    /**
     * 获取热门指数
     * 
     * @param topN 返回数量
     * @return 热门指数列表
     */
    List<Map<String, String>> getHotIndexes(int topN);
    /**
     * 获取期货指数合约（仅参考）
     * 
     * @param topN 返回数量
     * @return 期货指数合约列表
     */
    List<Map<String, String>> getFuturesIndexes(int topN);
    /**
     * 获取期货品种统计信息
     * 
     * @return 品种统计信息
     */
    Map<String, Map<String, Object>> getFuturesInfo();
    /**
     * 获取综合热门股票（成交额+换手率+涨跌幅）
     * 
     * @param topN 返回数量
     * @return 综合排名股票列表
     */
    List<Map<String, String>> getHotStocksComprehensive(int topN);
    
}