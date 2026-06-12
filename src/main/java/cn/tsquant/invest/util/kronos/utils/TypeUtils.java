/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */

package cn.tsquant.invest.util.kronos.utils;

import cn.tsquant.invest.util.kronos.config.KronosConfig;

/**
 * 常用类别工具. <br/>
 * 
 * <br/>
 * Date: 2026/06/10 23:07:58 <br/>
 * @author liebin.zheng
 */
public class TypeUtils {
	
	/**
     * 获取资产类型中文名称
     */
    public static String getAssetTypeName(String assetType) {
        switch (assetType) {
            case "stock": return "股票";
            case "fund": return "基金";
            case "futures": return "期货";
            case "index": return "股指";
            default: return "未知";
        }
    }
    
    /**
     * 获取交易所中文名称
     */
    public static String getExchangeName(String exchange) {
        return KronosConfig.EXCHANGE_NAMES.getOrDefault(exchange, exchange);
    }

}

