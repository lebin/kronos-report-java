/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.data.local;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import com.opencsv.exceptions.CsvException;

import cn.tsquant.invest.util.kronos.config.KronosConfig;
import cn.tsquant.invest.util.kronos.data.DataService;
import cn.tsquant.invest.util.kronos.data.bo.AssetInfo;
import cn.tsquant.invest.util.kronos.utils.CodeUtils;
import cn.tsquant.invest.util.kronos.utils.CsvLoader;

/**
 * 最后交易日数据加载器. <br/>
 * 
 * 从各交易所CSV文件读取最新交易日数据，支持热门排行、指数过滤等功能
 * 支持根据配置自动切换数据来源（本地文件 / HTTP 网关）
 * 
 * <br/>
 * Date: 2026/06/10<br/>
 * @author liebin.zheng
 */
abstract class LastDayDataLoader implements DataService {
    
    private final Map<String, Map<String, List<String>>> cache = new HashMap<>();
    
    // ==================== 本地数据加载方法 ====================
    
    /**
     * 加载指定交易所的数据（本地模式）
     * 
     * @param exchange 交易所代码
     * @return 数据映射
     * @throws IOException IO异常
     * @throws CsvException CSV解析异常
     */
    private Map<String, List<String>> loadExchangeData(String exchange) throws IOException, CsvException {
        if (cache.containsKey(exchange)) {
            return cache.get(exchange);
        }
        Path file = KronosConfig.LAST_DATA_ROOT.resolve(KronosConfig.EXCHANGE_FILES.get(exchange));
        if (!file.toFile().exists()) {
            return Map.of();
        }
        Map<String, List<String>> data = CsvLoader.readLastDayData(file);
        cache.put(exchange, data);
        return data;
    }
    
    /**
     * 根据代码获取最后交易日数据（本地模式）
     * 
     * @param code 股票/基金/期货代码
     * @param exchange 交易所
     * @return 数据映射
     * @throws IOException IO异常
     * @throws CsvException CSV解析异常
     */
    private Map<String, String> getInstrumentLastDayDataLocal(String code, String exchange) throws IOException, CsvException {
        if (exchange == null) {
            exchange = detectExchange(code);
            if (exchange == null) {
                return Map.of();
            }
        }
        
        Map<String, List<String>> data = loadExchangeData(exchange);
        List<String> codes = data.get("代码");
        if (codes == null) {
            return Map.of();
        }
        
        String formattedCode = CodeUtils.formatStockCode(code);
        for (int i = 0; i < codes.size(); i++) {
            String rawCode = codes.get(i);
            if (rawCode.equals(code) || rawCode.equals(formattedCode)) {
                Map<String, String> result = new HashMap<>();
                List<String> colNames = List.of("代码", "名称", "收盘", "成交量", "成交金额", "涨跌幅度", "最高", "最低", "开盘", "换手率");
                for (String col : colNames) {
                    List<String> values = data.get(col);
                    result.put(col, values != null && i < values.size() ? values.get(i) : "");
                }
                return result;
            }
        }
        return Map.of();
    }
    
    /**
     * 检测代码所属的交易所（本地模式）
     * 
     * @param code 代码
     * @return 交易所代码，未找到返回null
     */
    private String detectExchange(String code) {
        try {
            AssetInfo asset = identifyAsset(code);
            return asset.exchange;
        } catch (Exception e) {
            Set<String> exchangeKeys = KronosConfig.EXCHANGE_FILES.keySet();
            for (String ex : exchangeKeys) {
                try {
                    Map<String, List<String>> data = loadExchangeData(ex);
                    List<String> codes = data.get("代码");
                    if (codes != null && codes.contains(code)) {
                        return ex;
                    }
                } catch (Exception ignored) {
                }
            }
        }
        return null;
    }
    
    // ==================== 公开API（支持网关切换） ====================
    
    /**
     * 根据代码获取最后交易日数据
     * 
     * @param code 股票/基金/期货代码
     * @return 数据映射
     */
    @Override
    public Map<String, String> getInstrumentLastDayData(String code) {
        try {
            return getInstrumentLastDayDataLocal(code, null);
        } catch (Exception e) {
            System.err.println("获取最后交易日数据失败: " + code + " - " + e.getMessage());
            return Map.of();
        }
    }
    
    /**
     * 根据代码和交易所获取最后交易日数据
     * 
     * @param code 股票/基金/期货代码
     * @param exchange 交易所
     * @return 数据映射
     */
    @Override
    public Map<String, String> getInstrumentLastDayData(String code, String exchange) {
        try {
            return getInstrumentLastDayDataLocal(code, exchange);
        } catch (Exception e) {
            System.err.println("获取最后交易日数据失败: " + code + " - " + e.getMessage());
            return Map.of();
        }
    }
    
    /**
     * 批量获取多个代码的最后交易日数据
     * 
     * @param codes 代码列表
     * @return 代码到数据的映射
     */
    @Override
    public Map<String, Map<String, String>> getInstrumentLastDayDataBatch(List<String> codes) {
        Map<String, Map<String, String>> results = new HashMap<>();
        for (String code : codes) {
            Map<String, String> data = getInstrumentLastDayData(code);
            if (!data.isEmpty()) {
                results.put(code, data);
            }
        }
        return results;
    }
    
    /**
     * 获取热门股票
     * 
     * @param topN 返回数量
     * @return 热门股票列表
     */
    @Override
    public List<Map<String, String>> getHotStocks(int topN) {
        try {
            return getHotStocksLocal(topN);
        } catch (Exception e) {
            System.err.println("获取热门股票失败: " + e.getMessage());
            return List.of();
        }
    }
    
    /**
     * 获取热门股票（本地模式）
     */
    private List<Map<String, String>> getHotStocksLocal(int topN) throws IOException, CsvException {
        List<Map<String, String>> stocks = new ArrayList<>();
        List<String> stockExchanges = List.of("bse", "sse", "szse");
        
        for (String exchange : stockExchanges) {
            Map<String, List<String>> data = loadExchangeData(exchange);
            List<String> codes = data.get("代码");
            List<String> amounts = data.get("成交金额");
            List<String> changePcts = data.get("涨跌幅度");
            List<String> names = data.get("名称");
            
            if (codes == null || amounts == null) {
                continue;
            }
            
            for (int i = 0; i < codes.size(); i++) {
                String code = codes.get(i);
                // 跳过指数合约
                if (code.startsWith("zs_") || CodeUtils.isFuturesIndexCode(code)) {
                    continue;
                }
                try {
                    double amount = Double.parseDouble(amounts.get(i));
                    double changePct = 0.0;
                    if (changePcts != null && i < changePcts.size()) {
                        changePct = Double.parseDouble(changePcts.get(i));
                    }
                    String name = (names != null && i < names.size()) ? names.get(i) : code;
                    
                    Map<String, String> item = new HashMap<>();
                    item.put("code", code);
                    item.put("name", name);
                    item.put("amount", String.valueOf(amount));
                    item.put("changePct", String.format("%.2f", changePct));
                    stocks.add(item);
                } catch (NumberFormatException ignored) {
                }
            }
        }
        
        stocks.sort((a, b) -> {
            double aAmount = Double.parseDouble(a.get("amount"));
            double bAmount = Double.parseDouble(b.get("amount"));
            return Double.compare(bAmount, aAmount);
        });
        
        return stocks.stream().limit(topN).collect(Collectors.toList());
    }
    
    /**
     * 获取热门基金
     * 
     * @param topN 返回数量
     * @return 热门基金列表
     */
    @Override
    public List<Map<String, String>> getHotFunds(int topN) {
        try {
            return getHotFundsLocal(topN);
        } catch (Exception e) {
            System.err.println("获取热门基金失败: " + e.getMessage());
            return List.of();
        }
    }
    
    /**
     * 获取热门基金（本地模式）
     */
    private List<Map<String, String>> getHotFundsLocal(int topN) throws IOException, CsvException {
        List<Map<String, String>> funds = new ArrayList<>();
        List<String> fundExchanges = List.of("sse", "szse");
        
        for (String exchange : fundExchanges) {
            Map<String, List<String>> data = loadExchangeData(exchange);
            List<String> codes = data.get("代码");
            List<String> amounts = data.get("成交金额");
            List<String> changePcts = data.get("涨跌幅度");
            List<String> names = data.get("名称");
            
            if (codes == null || amounts == null) {
                continue;
            }
            
            for (int i = 0; i < codes.size(); i++) {
                String code = codes.get(i);
                // 基金代码特征：以1、5、8开头
                if (!code.matches("^[158]\\d{5}$")) {
                    continue;
                }
                try {
                    double amount = Double.parseDouble(amounts.get(i));
                    double changePct = 0.0;
                    if (changePcts != null && i < changePcts.size()) {
                        changePct = Double.parseDouble(changePcts.get(i));
                    }
                    String name = (names != null && i < names.size()) ? names.get(i) : code;
                    
                    Map<String, String> item = new HashMap<>();
                    item.put("code", code);
                    item.put("name", name);
                    item.put("amount", String.valueOf(amount));
                    item.put("changePct", String.format("%.2f", changePct));
                    funds.add(item);
                } catch (NumberFormatException ignored) {
                }
            }
        }
        
        funds.sort((a, b) -> {
            double aAmount = Double.parseDouble(a.get("amount"));
            double bAmount = Double.parseDouble(b.get("amount"));
            return Double.compare(bAmount, aAmount);
        });
        
        return funds.stream().limit(topN).collect(Collectors.toList());
    }
    
    /**
     * 获取热门期货
     * 
     * @param topN 返回数量
     * @return 热门期货列表
     */
    @Override
    public List<Map<String, String>> getHotFutures(int topN) {
        try {
            return getHotFuturesLocal(topN);
        } catch (Exception e) {
            System.err.println("获取热门期货失败: " + e.getMessage());
            return List.of();
        }
    }
    
    /**
     * 获取热门期货（本地模式）
     */
    private List<Map<String, String>> getHotFuturesLocal(int topN) throws IOException, CsvException {
        List<Map<String, String>> futures = new ArrayList<>();
        List<String> futuresExchanges = List.of("shfe", "dce", "czce", "cffex", "ine", "gfex");
        
        for (String exchange : futuresExchanges) {
            Map<String, List<String>> data = loadExchangeData(exchange);
            List<String> codes = data.get("代码");
            List<String> amounts = data.get("成交金额");
            List<String> changePcts = data.get("涨跌幅度");
            List<String> names = data.get("名称");
            
            if (codes == null || amounts == null) {
                continue;
            }
            
            for (int i = 0; i < codes.size(); i++) {
                String code = codes.get(i);
                // 跳过指数合约（00结尾）
                if (CodeUtils.isFuturesIndexCode(code)) {
                    continue;
                }
                try {
                    double amount = Double.parseDouble(amounts.get(i));
                    double changePct = 0.0;
                    if (changePcts != null && i < changePcts.size()) {
                        changePct = Double.parseDouble(changePcts.get(i));
                    }
                    String name = (names != null && i < names.size()) ? names.get(i) : code;
                    
                    Map<String, String> item = new HashMap<>();
                    item.put("code", code);
                    item.put("name", name);
                    item.put("amount", String.valueOf(amount));
                    item.put("changePct", String.format("%.2f", changePct));
                    futures.add(item);
                } catch (NumberFormatException ignored) {
                }
            }
        }
        
        futures.sort((a, b) -> {
            double aAmount = Double.parseDouble(a.get("amount"));
            double bAmount = Double.parseDouble(b.get("amount"));
            return Double.compare(bAmount, aAmount);
        });
        
        return futures.stream().limit(topN).collect(Collectors.toList());
    }
    
    /**
     * 获取热门指数
     * 
     * @param topN 返回数量
     * @return 热门指数列表
     */
    @Override
    public List<Map<String, String>> getHotIndexes(int topN) {
        try {
            return getHotIndexesLocal(topN);
        } catch (Exception e) {
            System.err.println("获取热门指数失败: " + e.getMessage());
            return List.of();
        }
    }
    
    /**
     * 获取热门指数（本地模式）
     */
    private List<Map<String, String>> getHotIndexesLocal(int topN) throws IOException, CsvException {
        List<Map<String, String>> indexes = new ArrayList<>();
        Map<String, List<String>> data = loadExchangeData("idx");
        List<String> codes = data.get("代码");
        List<String> amounts = data.get("成交金额");
        List<String> changePcts = data.get("涨跌幅度");
        List<String> names = data.get("名称");
        
        if (codes == null || amounts == null) {
            return List.of();
        }
        
        for (int i = 0; i < codes.size(); i++) {
            String code = codes.get(i);
            if (!code.startsWith("zs_")) {
                continue;
            }
            try {
                double amount = Double.parseDouble(amounts.get(i));
                double changePct = 0.0;
                if (changePcts != null && i < changePcts.size()) {
                    changePct = Double.parseDouble(changePcts.get(i));
                }
                String name = (names != null && i < names.size()) ? names.get(i) : code;
                
                Map<String, String> item = new HashMap<>();
                item.put("code", code);
                item.put("name", name);
                item.put("amount", String.valueOf(amount));
                item.put("changePct", String.format("%.2f", changePct));
                indexes.add(item);
            } catch (NumberFormatException ignored) {
            }
        }
        
        indexes.sort((a, b) -> {
            double aAmount = Double.parseDouble(a.get("amount"));
            double bAmount = Double.parseDouble(b.get("amount"));
            return Double.compare(bAmount, aAmount);
        });
        
        return indexes.stream().limit(topN).collect(Collectors.toList());
    }
    
    /**
     * 获取期货指数合约（仅参考）
     * 
     * @param topN 返回数量
     * @return 期货指数合约列表
     */
    @Override
    public List<Map<String, String>> getFuturesIndexes(int topN) {
        try {
            return getFuturesIndexesLocal(topN);
        } catch (Exception e) {
            System.err.println("获取期货指数合约失败: " + e.getMessage());
            return List.of();
        }
    }
    
    /**
     * 获取期货指数合约（本地模式）
     */
    private List<Map<String, String>> getFuturesIndexesLocal(int topN) throws IOException, CsvException {
        List<Map<String, String>> indexes = new ArrayList<>();
        List<String> futuresExchanges = List.of("shfe", "dce", "czce", "cffex", "ine", "gfex");
        
        for (String exchange : futuresExchanges) {
            Map<String, List<String>> data = loadExchangeData(exchange);
            List<String> codes = data.get("代码");
            List<String> amounts = data.get("成交金额");
            List<String> changePcts = data.get("涨跌幅度");
            List<String> names = data.get("名称");
            
            if (codes == null || amounts == null) {
                continue;
            }
            
            for (int i = 0; i < codes.size(); i++) {
                String code = codes.get(i);
                if (!CodeUtils.isFuturesIndexCode(code)) {
                    continue;
                }
                try {
                    double amount = Double.parseDouble(amounts.get(i));
                    double changePct = 0.0;
                    if (changePcts != null && i < changePcts.size()) {
                        changePct = Double.parseDouble(changePcts.get(i));
                    }
                    String name = (names != null && i < names.size()) ? names.get(i) : code;
                    
                    Map<String, String> item = new HashMap<>();
                    item.put("code", code);
                    item.put("name", name);
                    item.put("amount", String.valueOf(amount));
                    item.put("changePct", String.format("%.2f", changePct));
                    indexes.add(item);
                } catch (NumberFormatException ignored) {
                }
            }
        }
        
        indexes.sort((a, b) -> {
            double aAmount = Double.parseDouble(a.get("amount"));
            double bAmount = Double.parseDouble(b.get("amount"));
            return Double.compare(bAmount, aAmount);
        });
        
        return indexes.stream().limit(topN).collect(Collectors.toList());
    }
    
    /**
     * 获取期货品种统计信息
     * 
     * @return 品种统计信息
     */
    @Override
    public Map<String, Map<String, Object>> getFuturesInfo() {
        try {
            return getFuturesInfoLocal();
        } catch (Exception e) {
            System.err.println("获取期货品种统计失败: " + e.getMessage());
            return Map.of();
        }
    }
    
    /**
     * 获取期货品种统计信息（本地模式）
     */
    private Map<String, Map<String, Object>> getFuturesInfoLocal() throws IOException, CsvException {
        Map<String, Map<String, Object>> productStats = new HashMap<>();
        List<String> futuresExchanges = List.of("shfe", "dce", "czce", "cffex", "ine", "gfex");
        
        for (String exchange : futuresExchanges) {
            Map<String, List<String>> data = loadExchangeData(exchange);
            List<String> codes = data.get("代码");
            List<String> amounts = data.get("成交金额");
            List<String> volumes = data.get("成交量");
            List<String> names = data.get("名称");
            
            if (codes == null) {
                continue;
            }
            
            for (int i = 0; i < codes.size(); i++) {
                String code = codes.get(i);
                // 跳过指数合约
                if (CodeUtils.isFuturesIndexCode(code)) {
                    continue;
                }
                
                String productCode = CodeUtils.getFuturesProductCode(code);
                if (productCode == null) {
                    continue;
                }
                
                if (!productStats.containsKey(productCode)) {
                    Map<String, Object> stats = new HashMap<>();
                    stats.put("product_code", productCode);
                    stats.put("product_name", (names != null && i < names.size()) ? names.get(i) : productCode);
                    stats.put("contracts", new ArrayList<Map<String, String>>());
                    stats.put("total_volume", 0L);
                    stats.put("total_amount", 0.0);
                    stats.put("max_volume", 0L);
                    productStats.put(productCode, stats);
                }
                
                Map<String, Object> stats = productStats.get(productCode);
                
                long volume = 0L;
                if (volumes != null && i < volumes.size()) {
                    volume = (long) Double.parseDouble(volumes.get(i));
                }
                double amount = 0.0;
                if (amounts != null && i < amounts.size()) {
                    amount = Double.parseDouble(amounts.get(i));
                }
                
                long totalVolume = (long) stats.get("total_volume") + volume;
                double totalAmount = (double) stats.get("total_amount") + amount;
                stats.put("total_volume", totalVolume);
                stats.put("total_amount", totalAmount);
                
                long maxVolume = (long) stats.getOrDefault("max_volume", 0L);
                if (volume > maxVolume) {
                    stats.put("max_volume", volume);
                    Map<String, String> mainContract = new HashMap<>();
                    mainContract.put("code", code);
                    mainContract.put("name", (names != null && i < names.size()) ? names.get(i) : code);
                    mainContract.put("volume", String.valueOf(volume));
                    mainContract.put("amount", String.valueOf(amount));
                    stats.put("main_contract", mainContract);
                }
                
                @SuppressWarnings("unchecked")
                List<Map<String, String>> contracts = (List<Map<String, String>>) stats.get("contracts");
                Map<String, String> contractInfo = new HashMap<>();
                contractInfo.put("code", code);
                contractInfo.put("name", (names != null && i < names.size()) ? names.get(i) : code);
                contractInfo.put("volume", String.valueOf(volume));
                contractInfo.put("amount", String.valueOf(amount));
                contracts.add(contractInfo);
            }
        }
        
        return productStats;
    }
    
    /**
     * 获取综合热门股票（成交额+换手率+涨跌幅）
     * 
     * @param topN 返回数量
     * @return 综合排名股票列表
     */
    @Override
    public List<Map<String, String>> getHotStocksComprehensive(int topN) {
        try {
            return getHotStocksComprehensiveLocal(topN);
        } catch (Exception e) {
            System.err.println("获取综合热门股票失败: " + e.getMessage());
            return List.of();
        }
    }
    
    /**
     * 获取综合热门股票（本地模式）
     */
    private List<Map<String, String>> getHotStocksComprehensiveLocal(int topN) throws IOException, CsvException {
        List<Map<String, String>> stocks = new ArrayList<>();
        List<String> stockExchanges = List.of("bse", "sse", "szse");
        
        for (String exchange : stockExchanges) {
            Map<String, List<String>> data = loadExchangeData(exchange);
            List<String> codes = data.get("代码");
            List<String> amounts = data.get("成交金额");
            List<String> changePcts = data.get("涨跌幅度");
            List<String> turnoverRates = data.get("换手率");
            List<String> names = data.get("名称");
            
            if (codes == null || amounts == null) {
                continue;
            }
            
            for (int i = 0; i < codes.size(); i++) {
                String code = codes.get(i);
                if (code.startsWith("zs_") || CodeUtils.isFuturesIndexCode(code)) {
                    continue;
                }
                if (!code.matches("^\\d{6}$")) {
                    continue;
                }
                
                try {
                    double amount = Double.parseDouble(amounts.get(i));
                    double changePct = 0.0;
                    if (changePcts != null && i < changePcts.size()) {
                        changePct = Double.parseDouble(changePcts.get(i));
                    }
                    double turnoverRate = 0.0;
                    if (turnoverRates != null && i < turnoverRates.size()) {
                        turnoverRate = Double.parseDouble(turnoverRates.get(i));
                    }
                    String name = (names != null && i < names.size()) ? names.get(i) : code;
                    
                    Map<String, String> item = new HashMap<>();
                    item.put("code", code);
                    item.put("name", name);
                    item.put("amount", String.valueOf(amount));
                    item.put("changePct", String.format("%.2f", changePct));
                    item.put("turnoverRate", String.format("%.2f", turnoverRate));
                    stocks.add(item);
                } catch (NumberFormatException ignored) {
                }
            }
        }
        
        // 计算综合得分
        double maxAmount = 1.0;
        double maxTurnover = 1.0;
        double maxChangeAbs = 1.0;
        
        for (Map<String, String> stock : stocks) {
            maxAmount = Math.max(maxAmount, Double.parseDouble(stock.get("amount")));
            maxTurnover = Math.max(maxTurnover, Double.parseDouble(stock.get("turnoverRate")));
            maxChangeAbs = Math.max(maxChangeAbs, Math.abs(Double.parseDouble(stock.get("changePct"))));
        }
        
        for (Map<String, String> stock : stocks) {
            double amountScore = Double.parseDouble(stock.get("amount")) / maxAmount * 35.0;
            double turnoverScore = Double.parseDouble(stock.get("turnoverRate")) / maxTurnover * 35.0;
            double changeScore = Math.abs(Double.parseDouble(stock.get("changePct"))) / maxChangeAbs * 30.0;
            double totalScore = amountScore + turnoverScore + changeScore;
            stock.put("hot_score", String.format("%.2f", totalScore));
        }
        
        stocks.sort((a, b) -> {
            double aScore = Double.parseDouble(a.get("hot_score"));
            double bScore = Double.parseDouble(b.get("hot_score"));
            return Double.compare(bScore, aScore);
        });
        
        return stocks.stream().limit(topN).collect(Collectors.toList());
    }
    
    /**
     * 重新加载数据（清除缓存）
     * 
     * @param exchange 交易所（可选，为null时清除所有缓存）
     */
    public void reload(String exchange) {
        if (exchange == null) {
            cache.clear();
        } else {
            cache.remove(exchange);
        }
    }
    
}