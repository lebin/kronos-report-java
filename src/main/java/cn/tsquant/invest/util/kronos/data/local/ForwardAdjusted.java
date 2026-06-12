/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.data.local;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.TypeReference;

import cn.tsquant.invest.util.kronos.data.bo.EquityItem;
import cn.tsquant.invest.util.kronos.data.bo.KLine;
import cn.tsquant.invest.util.kronos.utils.AdjustedUtils;

/**
 * 前复权计算类. <br/>
 * 
 * 基于分红送股数据计算复权因子，生成前复权K线数据
 * 
 * <br/>
 * Date: 2026/06/10<br/>
 * @author liebin.zheng
 */
class ForwardAdjusted {
    
    private static final Path EQUITY_ROOT = Paths.get("/home/liebin/dev/data/equity");
    
    private ForwardAdjusted() {}
    
    /**
     * 获取前复权K线数据
     * 
     * @param klines 原始K线数据
     * @param symbol 股票代码
     * @return 前复权后的K线数据
     */
    public static List<KLine> getForwardAdjusted(List<KLine> klines, String symbol) {
        List<EquityItem> equities = loadEquityData(symbol);
        if (equities.isEmpty()) return klines;
        return AdjustedUtils.getForwardAdjusted(klines, equities);
    }
    
    /**
     * 加载分红送股数据
     * 
     * @param symbol 股票代码
     * @return 分红送股列表
     */
    private static List<EquityItem> loadEquityData(String symbol) {
        String prefix = symbol.substring(0, 3);
        Path file = EQUITY_ROOT.resolve("stock_equity_" + prefix + ".json");
        if (!file.toFile().exists()) return List.of();
        try {
            String content = java.nio.file.Files.readString(file);
            Map<String, List<Map<String, Object>>> data = JSON.parseObject(
                content, 
                new TypeReference<Map<String, List<Map<String, Object>>>>() {}
            );
            List<Map<String, Object>> list = data.get(symbol);
            if (list == null) return List.of();
            List<EquityItem> items = new ArrayList<>();
            for (Map<String, Object> map : list) {
                items.add(new EquityItem(
                    (String) map.get("exDate"),
                    ((Number) map.getOrDefault("eachBonus", 0)).doubleValue(),
                    ((Number) map.getOrDefault("eachGiveShares", 0)).doubleValue()
                ));
            }
            items.sort(Comparator.comparing(a -> a.exDate));
            return items;
        } catch (Exception e) {
            return List.of();
        }
    }
}