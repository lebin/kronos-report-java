/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.utils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import cn.tsquant.invest.util.kronos.data.bo.EquityItem;
import cn.tsquant.invest.util.kronos.data.bo.KLine;

/**
 * 复权计算工具类. <br/>
 * 
 * <br/>
 * Date: 2026/06/10 21:04:38 <br/>
 * @author liebin.zheng
 */
public class AdjustedUtils {
	
	/**
     * 获取前复权K线数据
     * 
     * @param klines 原始K线数据
     * @param symbol 股票代码
     * @return 前复权后的K线数据
     */
    public static List<KLine> getForwardAdjusted(List<KLine> klines, List<EquityItem> equities) {
        
        double[] factors = calculateFactors(klines, equities);
        
        List<KLine> adjusted = new ArrayList<>();
        for (int i = 0; i < klines.size(); i++) {
            KLine k = klines.get(i);
            double factor = factors[i];
            adjusted.add(new KLine(
                k.dateTime,
                k.open / factor,
                k.high / factor,
                k.low / factor,
                k.close / factor,
                k.volume * factor,
                k.amount * factor
            ));
        }
        return adjusted;
    }
	
	/**
     * 计算复权因子
     * 
     * @param klines K线数据
     * @param equities 分红送股列表
     * @return 复权因子数组
     */
    public static double[] calculateFactors(List<KLine> klines, List<EquityItem> equities) {
        int n = klines.size();
        double[] factors = new double[n];
        Arrays.fill(factors, 1.0);
        
        Map<String, Double> registerFactors = new HashMap<>();
        for (EquityItem eq : equities) {
            int exIdx = -1;
            for (int i = 0; i < n; i++) {
                if (klines.get(i).dateTime.toLocalDate().toString().replace("-", "").equals(eq.exDate)) {
                    exIdx = i;
                    break;
                }
            }
            if (exIdx <= 0) continue;
            
            KLine regKline = klines.get(exIdx - 1);
            double theoretical = regKline.close;
            if (eq.eachGiveShares > 0) {
                theoretical = theoretical * 10 / (10 + eq.eachGiveShares);
            }
            if (eq.eachBonus > 0) {
                theoretical = theoretical - eq.eachBonus / 10;
            }
            if (theoretical > 0) {
                registerFactors.put(klines.get(exIdx - 1).dateTime.toLocalDate().toString(), regKline.close / theoretical);
            }
        }
        
        double cumulative = 1.0;
        for (int i = n - 1; i >= 0; i--) {
            String date = klines.get(i).dateTime.toLocalDate().toString();
            if (registerFactors.containsKey(date)) {
                cumulative *= registerFactors.get(date);
            }
            factors[i] = cumulative;
        }
        return factors;
    }

}

