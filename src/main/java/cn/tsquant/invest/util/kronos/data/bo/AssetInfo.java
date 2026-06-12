/**
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */

package cn.tsquant.invest.util.kronos.data.bo;

/**
 * 资产信息. <br/>
 * 
 * <br/>
 * Date: 2026/06/10 20:49:12 <br/>
 * @author liebin.zheng
 */
public class AssetInfo {
    public final String type;
    public final String exchange;
    public final String originalVariety;
    
    public AssetInfo(String type, String exchange, String originalVariety) {
        this.type = type;
        this.exchange = exchange;
        this.originalVariety = originalVariety;
    }
}

