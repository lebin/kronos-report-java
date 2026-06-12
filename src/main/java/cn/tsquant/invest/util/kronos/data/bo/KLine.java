/**
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */

package cn.tsquant.invest.util.kronos.data.bo;

import java.time.LocalDateTime;

/**
 * K线数据类. <br/>
 * 封装单根K线的OHLCV数据
 * 
 * <br/>
 * Date: 2026/06/10 20:45:59 <br/>
 * @author liebin.zheng
 */
public class KLine {
    public final LocalDateTime dateTime;
    public final double open;
    public final double high;
    public final double low;
    public final double close;
    public final double volume;
    public final double amount;
    
    public KLine(LocalDateTime dateTime, double open, double high, double low, double close, double volume, double amount) {
        this.dateTime = dateTime;
        this.open = open;
        this.high = high;
        this.low = low;
        this.close = close;
        this.volume = volume;
        this.amount = amount;
    }
}

