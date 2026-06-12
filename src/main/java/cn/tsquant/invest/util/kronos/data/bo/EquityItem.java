/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */

package cn.tsquant.invest.util.kronos.data.bo;

/**
 * 分红送股信息内部类. <br/>
 * 
 * <br/>
 * Date: 2026/06/10 20:41:16 <br/>
 * @author liebin.zheng
 */
public class EquityItem {
	
	public final String exDate;
	public final double eachBonus;
	public final double eachGiveShares;
    
    public EquityItem(String exDate, double eachBonus, double eachGiveShares) {
        this.exDate = exDate;
        this.eachBonus = eachBonus;
        this.eachGiveShares = eachGiveShares;
    }
}

