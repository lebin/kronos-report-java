/**
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.data.bo;

/**
 * 期货品种信息类. <br/>
 * 
 * 封装期货品种的名称、交易所、代码等信息
 * 
 * <br/>
 * Date: 2026/06/10<br/>
 * @author liebin.zheng
 */
public class FuturesInfo {
    
	public final String name;
	public final String exchange;
	public final String code;
    
    public FuturesInfo(String name, String exchange, String code) {
        this.name = name;
        this.exchange = exchange;
        this.code = code;
    }
    
    @Override
    public String toString() {
        return "FuturesInfo{name='" + name + "', exchange='" + exchange + "', code='" + code + "'}";
    }
}