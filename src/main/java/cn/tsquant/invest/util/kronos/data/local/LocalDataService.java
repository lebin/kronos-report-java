/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.data.local;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.stream.Collectors;

import com.opencsv.exceptions.CsvException;

import cn.tsquant.invest.util.kronos.config.KronosConfig;
import cn.tsquant.invest.util.kronos.data.bo.AssetInfo;
import cn.tsquant.invest.util.kronos.data.bo.FuturesInfo;
import cn.tsquant.invest.util.kronos.data.bo.FuturesParsed;
import cn.tsquant.invest.util.kronos.data.bo.KLine;
import cn.tsquant.invest.util.kronos.enums.SecType;
import cn.tsquant.invest.util.kronos.utils.CodeUtils;
import cn.tsquant.invest.util.kronos.utils.CsvLoader;
import cn.tsquant.invest.util.kronos.utils.SecTypeUtils;
import cn.tsquant.invest.util.kronos.utils.TradeDateUtils;

/**
 * 本地文件数据提供者. <br/>
 * 
 * 从本地 CSV 文件读取数据
 * 
 * <br/>
 * Date: 2026/06/10<br/>
 * @author liebin.zheng
 */
public class LocalDataService extends LastDayDataLoader {
    
	private Set<String> holidays = new ConcurrentSkipListSet<>();
	
    // ==================== 本地数据加载方法 ====================
    
    /**
     * 获取数据文件路径（本地模式专用）
     */
    private static Path getDataFilePath(String code, AssetInfo assetInfo) {
        String exchange = assetInfo.exchange;
        if ("stock".equals(assetInfo.type) || "fund".equals(assetInfo.type)) {
            String subDir = code.substring(0, 3);
            return KronosConfig.DATA_ROOT.resolve(exchange).resolve(subDir).resolve(code + "_d.csv");
        } else if ("index".equals(assetInfo.type)) {
            String subDir = code.substring(0, 4);
            return KronosConfig.DATA_ROOT.resolve(exchange).resolve(subDir).resolve(code + "_d.csv");
        } else {
            FuturesParsed parsed = CodeUtils.parseFuturesCode(code, exchange);
            return KronosConfig.DATA_ROOT.resolve(exchange).resolve(parsed.variety).resolve(parsed.shortCode + "_d.csv");
        }
    }
    
    @Override
    public List<KLine> getKlines(String code, LocalDate startDate, LocalDate endDate, boolean adjustForward) {
        try {
            AssetInfo assetInfo = identifyAsset(code);
            Path filePath = getDataFilePath(code, assetInfo);
            
            if (!Files.exists(filePath)) {
                return List.of();
            }
            
            Map<String, List<String>> dataMap = CsvLoader.readCsvAsStringMap(filePath);
            List<KLine> allKlines = CsvLoader.toKLines(dataMap);
            
            LocalDateTime start = startDate != null ? TradeDateUtils.toKlineDateTime(startDate) : null;
            LocalDateTime end = endDate != null ? TradeDateUtils.toKlineDateTime(endDate) : null;
            
            List<KLine> filtered = allKlines.stream()
                    .filter(k -> start == null || !k.dateTime.isBefore(start))
                    .filter(k -> end == null || !k.dateTime.isAfter(end))
                    .collect(Collectors.toList());
            
            if (adjustForward && ("stock".equals(assetInfo.type) || "fund".equals(assetInfo.type))) {
                filtered = ForwardAdjusted.getForwardAdjusted(filtered, code);
            }
            return filtered;
        } catch (IOException | CsvException e) {
            throw new RuntimeException("加载K线数据失败: " + code, e);
        }
    }
    
    // ==================== 名称映射 ====================
    
    @Override
    public String getStockName(String code) {
        return Mappings.getStockName(code);
    }
    
    @Override
    public String getFundName(String code) {
        return Mappings.getFundName(code);
    }
    
    @Override
    public String getIndexName(String code) {
    	return Mappings.getIndexName(code);
    }
    
    @Override
	public String getFuturesNameByVariety(String variety) {
		return Mappings.getFuturesNameByVariety(variety);
	}
    
    @Override
    public String getNameByCode(String code) {
    	SecType secType = SecTypeUtils.getSecType(code);
    	switch (secType) {
		case f:
			return getFuturesNameByVariety(code.replaceAll("[(0-9)]", ""));
		case s:
			return getStockName(code);
		case d:
			return getFundName(code);
		case i:
			return getIndexName(code);
		default:
			throw new IllegalArgumentException("代码格式错误: " + code);
		}
    }

	@Override
	public String getFuturesExchangeByVariety(String variety) {
		return Mappings.getFuturesExchangeByVariety(variety);
	}

	@Override
	public FuturesInfo getFuturesInfoByVariety(String variety) {
		return Mappings.getFuturesInfoByVariety(variety);
	}
    
    // ==================== 交易日历 ====================
    
	/**
     * 获取节假日列表
     * 
     * @return 节假日列表（YYYYMMDD格式）
     */
    @Override
    public Set<String> getHolidays() {
    	loadHolidays();
    	return holidays;
//        return new ArrayList<>(holidays);
    }
    
    private void loadHolidays() {
        try {
        	if(holidays.isEmpty()) {
        		if(Files.exists(KronosConfig.HOLIDAY_FILE)) {
        			Files.lines(KronosConfig.HOLIDAY_FILE)
        			.map(String::trim)
        			.filter(line -> line.length() == 8 && line.matches("\\d+"))
        			.forEach(holidays::add);
        		}
        	}
        } catch (IOException e) {
            System.err.println("⚠️ 加载节假日文件失败: " + e.getMessage());
        }
    }
    
}