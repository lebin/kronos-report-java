/**
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */

package cn.tsquant.invest.util.kronos.data.bo;

/**
 * 期货解析结果. <br/>
 * 
 * <br/>
 * Date: 2026/06/10 21:11:04 <br/>
 * @author liebin.zheng
 */
public class FuturesParsed {
    public final String variety;
    public final String shortCode;
    public final String original;
    public final boolean wasCorrected;
    
    public FuturesParsed(String variety, String shortCode, String original, boolean wasCorrected) {
        this.variety = variety;
        this.shortCode = shortCode;
        this.original = original;
        this.wasCorrected = wasCorrected;
    }

}

