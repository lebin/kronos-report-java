/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */

package cn.tsquant.invest.util.kronos.utils;

import java.util.regex.Pattern;

import cn.tsquant.invest.util.kronos.config.KronosConfig;
import cn.tsquant.invest.util.kronos.data.bo.FuturesParsed;

/**
 * 代码规范化工具类. <br/>
 * 
 * 提供期货代码大小写修正、股票代码补零等函数
 * 所有代码处理逻辑应通过此类统一调用
 * 
 * <br/>
 * Date: 2026/06/10 21:15:09 <br/>
 * @author liebin.zheng
 */
public class CodeUtils {
    
    private static final Pattern FUTURES_CODE_PATTERN = Pattern.compile("^([A-Za-z]+)(\\d{2,6})$");
    private static final Pattern DIGITS_PATTERN = Pattern.compile("^\\d+$");
    
    /**
     * 格式化股票/基金代码（补零到6位）
     */
    public static String formatStockCode(String code) {
        if (code == null) return null;
        String trimmed = code.trim();
        if (DIGITS_PATTERN.matcher(trimmed).matches()) {
            while (trimmed.length() < 6) {
                trimmed = "0" + trimmed;
            }
        }
        return trimmed;
    }
    
    /**
     * 根据交易所规则修正期货代码大小写
     * 
     * @param symbol 期货代码
     * @param exchange 交易所
     * @return 修正后的代码
     */
    public static String normalizeFuturesCase(String symbol, String exchange) {
        var matcher = FUTURES_CODE_PATTERN.matcher(symbol);
        if (!matcher.matches()) return symbol;
        String variety = matcher.group(1);
        String number = matcher.group(2);
        String corrected;
        if (KronosConfig.FUTURES_UPPERCASE_EXCHANGES.contains(exchange)) {
            corrected = variety.toUpperCase();
        } else {
            corrected = variety.toLowerCase();
        }
        if (corrected.equals(variety)) return symbol;
        return corrected + number;
    }
    
    /**
     * 解析期货代码，返回品种和短代码
     */
    public static FuturesParsed parseFuturesCode(String symbol, String exchange) {
        String normalized = normalizeFuturesCase(symbol, exchange);
        var matcher = FUTURES_CODE_PATTERN.matcher(normalized);
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Invalid futures code: " + symbol);
        }
        String variety = matcher.group(1);
        String numPart = matcher.group(2);
        String month = numPart.substring(Math.max(0, numPart.length() - 2));
        String shortCode = variety + month;
        return new FuturesParsed(variety, shortCode, symbol, !normalized.equals(symbol));
    }
    
    /**
     * 获取期货品种代码（去除月份后缀）
     */
    public static String getFuturesProductCode(String instrumentCode) {
        if (instrumentCode == null) return null;
        var matcher = FUTURES_CODE_PATTERN.matcher(instrumentCode);
        if (matcher.matches()) {
            return matcher.group(1).toUpperCase();
        }
        return null;
    }
    
    /**
     * 判断是否为期货指数合约（00结尾）
     */
    public static boolean isFuturesIndexCode(String code) {
        return code != null && code.matches("^[A-Za-z]+00$");
    }
    
}

