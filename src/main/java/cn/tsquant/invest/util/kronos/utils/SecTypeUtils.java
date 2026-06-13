/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */

package cn.tsquant.invest.util.kronos.utils;

import cn.tsquant.invest.util.kronos.config.KronosConfig;
import cn.tsquant.invest.util.kronos.enums.SecType;

/**
 * ADD Description. <br/>
 * 
 * <br/>
 * Date: 2026/06/13 13:05:28 <br/>
 * @author liebin.zheng
 */
public class SecTypeUtils {
	
	public static SecType getSecType(String code) {
		// 指数
        if (code.startsWith("zs_")) {
            if (!code.matches("zs_\\d{6}")) {
                throw new IllegalArgumentException("指数代码格式错误: " + code);
            }
            return SecType.i;
        }
        
        // 纯数字股票/基金
        if (code.matches("\\d{6}")) {
            char first = code.charAt(0);
            if (KronosConfig.STOCK_PREFIX_TO_EXCHANGE.containsKey(first)) {
                return SecType.s;
            } else if (KronosConfig.FUND_PREFIX_TO_EXCHANGE.containsKey(first)) {
                return SecType.d;
            }
        }
        
        // 期货
        if (code.matches("[A-Za-z]{1,2}[0-9]{0,4}")) {
            return SecType.f;
        }
        
        throw new IllegalArgumentException("无法识别的代码类别: " + code);
	}

}

