/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.utils;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.opencsv.CSVParser;
import com.opencsv.CSVParserBuilder;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import com.opencsv.exceptions.CsvException;

import cn.tsquant.invest.util.kronos.data.bo.KLine;

/**
 * CSV文件加载器. <br/>
 * 
 * 提供CSV文件读取功能，保留所有字段为字符串避免前导零丢失
 * 
 * <br/>
 * Date: 2026/06/10<br/>
 * @author liebin.zheng
 */
public class CsvLoader {
    
    private CsvLoader() {}
    
    /**
     * 读取CSV文件，返回列名到列数据列表的映射
     * 
     * @param filePath CSV文件路径
     * @return 列名 -> 列数据列表的映射
     * @throws IOException IO异常
     * @throws CsvException CSV解析异常
     */
    public static Map<String, List<String>> readCsvAsStringMap(Path filePath) throws IOException, CsvException {
        try (Reader reader = Files.newBufferedReader(filePath)) {
            CSVParser parser = new CSVParserBuilder().withSeparator(',').build();
            CSVReader csvReader = new CSVReaderBuilder(reader).withCSVParser(parser).build();
            List<String[]> allRows = csvReader.readAll();
            if (allRows.isEmpty()) return Map.of();
            
            String[] headers = allRows.get(0);
            Map<String, List<String>> dataMap = new LinkedHashMap<>();
            for (String header : headers) {
                dataMap.put(header, new ArrayList<>());
            }
            
            for (int i = 1; i < allRows.size(); i++) {
                String[] row = allRows.get(i);
                for (int j = 0; j < headers.length && j < row.length; j++) {
                    dataMap.get(headers[j]).add(row[j].trim());
                }
                for (int j = row.length; j < headers.length; j++) {
                    dataMap.get(headers[j]).add("");
                }
            }
            return dataMap;
        }
    }
    
    /**
     * 读取最新交易日数据（只保留最新日期）
     * 
     * @param filePath CSV文件路径
     * @return 过滤后的数据映射
     * @throws IOException IO异常
     * @throws CsvException CSV解析异常
     */
    public static Map<String, List<String>> readLastDayData(Path filePath) throws IOException, CsvException {
        Map<String, List<String>> allData = readCsvAsStringMap(filePath);
        if (allData.isEmpty()) return allData;
        
        List<String> dates = allData.get("日期");
        if (dates == null || dates.isEmpty()) return allData;
        
        String latestDate = dates.stream().max(String::compareTo).orElse(null);
        if (latestDate == null) return allData;
        
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < dates.size(); i++) {
            if (latestDate.equals(dates.get(i))) {
                indices.add(i);
            }
        }
        
        Map<String, List<String>> filtered = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> entry : allData.entrySet()) {
            List<String> colValues = new ArrayList<>();
            for (int idx : indices) {
                colValues.add(entry.getValue().get(idx));
            }
            filtered.put(entry.getKey(), colValues);
        }
        return filtered;
    }
    
    /**
     * 将CSV数据转换为K线对象列表
     * 
     * @param dataMap CSV数据映射
     * @return K线对象列表
     */
    public static List<KLine> toKLines(Map<String, List<String>> dataMap) {
        List<String> dates = dataMap.get("日期");
        if (dates == null) return List.of();
        
        List<String> opens = dataMap.getOrDefault("开盘", Collections.emptyList());
        List<String> highs = dataMap.getOrDefault("最高", Collections.emptyList());
        List<String> lows = dataMap.getOrDefault("最低", Collections.emptyList());
        List<String> closes = dataMap.getOrDefault("收盘", Collections.emptyList());
        List<String> volumes = dataMap.getOrDefault("成交量", Collections.emptyList());
        List<String> amounts = dataMap.getOrDefault("成交金额", Collections.emptyList());
        
        List<KLine> klines = new ArrayList<>();
        for (int i = 0; i < dates.size(); i++) {
            try {
                LocalDateTime dateTime = parseDateToKlineDateTime(dates.get(i));
                double open = parseDouble(opens.size() > i ? opens.get(i) : null);
                double high = parseDouble(highs.size() > i ? highs.get(i) : null);
                double low = parseDouble(lows.size() > i ? lows.get(i) : null);
                double close = parseDouble(closes.size() > i ? closes.get(i) : null);
                double volume = parseDouble(volumes.size() > i ? volumes.get(i) : null);
                double amount = parseDouble(amounts.size() > i ? amounts.get(i) : null);
                klines.add(new KLine(dateTime, open, high, low, close, volume, amount));
            } catch (Exception e) {
                // 忽略解析失败的行
            }
        }
        return klines;
    }
    
    /**
     * 解析日期字符串为K线时间点
     * 
     * @param dateStr 日期字符串
     * @return K线时间点
     */
    private static LocalDateTime parseDateToKlineDateTime(String dateStr) {
        String clean = dateStr.trim();
        if (clean.length() == 8 && clean.matches("\\d+")) {
            return TradeDateUtils.toKlineDateTime(TradeDateUtils.parseDate(clean));
        } else if (clean.contains("-")) {
            LocalDate date = LocalDate.parse(clean);
            return TradeDateUtils.toKlineDateTime(date);
        }
        throw new IllegalArgumentException("Unknown date format: " + dateStr);
    }
    
    /**
     * 解析字符串为double
     * 
     * @param str 字符串
     * @return double值
     */
    private static double parseDouble(String str) {
        if (str == null || str.isEmpty()) return 0.0;
        try {
            return Double.parseDouble(str);
        } catch (NumberFormatException e) {
            return 0.0;
        }
    }
    
}