/**
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */

package cn.tsquant.invest.util.kronos.data.bo;

import java.time.LocalDate;

/**
 * 交易日. <br/>
 * 
 * <br/>
 * Date: 2026/06/10 20:44:43 <br/>
 * @author liebin.zheng
 */
public class TradeDates {
    public final LocalDate lastTradeDate;
    public final LocalDate nextTradeDate;
    public TradeDates(LocalDate lastTradeDate, LocalDate nextTradeDate) {
        this.lastTradeDate = lastTradeDate;
        this.nextTradeDate = nextTradeDate;
    }
}

