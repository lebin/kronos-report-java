/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */

package cn.tsquant.invest.util.kronos.utils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import cn.tsquant.invest.util.kronos.data.DataService;
import cn.tsquant.invest.util.kronos.data.bo.TradeDates;

/**
 * 交易日历工具类. <br/>
 * 
 * 提供节假日加载、交易日判断、获取上一个/下一个交易日等功能
 * 
 * <br/>
 * Date: 2026/06/11 00:00:31 <br/>
 * @author liebin.zheng
 */
public class TradeCalendar {
	
	private static TradeCalendar instance;
    
    private Set<String> holidays = null;
    
    private TradeCalendar() {
    	this.holidays = DataService.getInstance().getHolidays();
    }
    
    public static synchronized TradeCalendar getInstance() {
        if (instance == null) {
            instance = new TradeCalendar();
        }
        return instance;
    }
    
    /**
     * 获取节假日列表
     * 
     * @return 节假日列表（YYYYMMDD格式）
     */
    public List<String> getHolidays() {
        return new ArrayList<>(holidays);
    }
    
    /**
     * 判断是否为周末
     */
    public boolean isWeekend(LocalDate date) {
        int dayOfWeek = date.getDayOfWeek().getValue();
        return dayOfWeek == 6 || dayOfWeek == 7;
    }
    
    /**
     * 判断是否为节假日
     */
    public boolean isHoliday(LocalDate date) {
        String yyyymmdd = TradeDateUtils.formatYyyyMmDd(date);
        // 固定节假日：1月1日，5月1日，10月1日
        if ((date.getMonthValue() == 1 && date.getDayOfMonth() == 1) ||
            (date.getMonthValue() == 5 && date.getDayOfMonth() == 1) ||
            (date.getMonthValue() == 10 && date.getDayOfMonth() == 1)) {
            return true;
        }
        return holidays.contains(yyyymmdd);
    }
    
    /**
     * 判断是否为交易日
     */
    public boolean isTradingDay(LocalDate date) {
        if (isWeekend(date)) return false;
        return !isHoliday(date);
    }
    
    /**
     * 获取指定日期之前的最后一个交易日
     */
    public LocalDate getLastTradingDay(LocalDate date) {
        LocalDate current = date.minusDays(1);
        while (!isTradingDay(current)) {
            current = current.minusDays(1);
        }
        return current;
    }
    
    /**
     * 获取指定日期之后的第一个交易日
     */
    public LocalDate getNextTradingDay(LocalDate date) {
        LocalDate current = date.plusDays(1);
        while (!isTradingDay(current)) {
            current = current.plusDays(1);
        }
        return current;
    }
    
    /**
     * 获取最近交易日和下一个交易日
     */
    public TradeDates getTradeDates(LocalDateTime now) {
        LocalDate today = now.toLocalDate();
        boolean afterClose = TradeDateUtils.isAfterClose(now);
        LocalDate lastTrade;
        if (afterClose && isTradingDay(today)) {
            lastTrade = today;
        } else {
            lastTrade = getLastTradingDay(today);
        }
        LocalDate nextTrade = getNextTradingDay(lastTrade);
        return new TradeDates(lastTrade, nextTrade);
    }
    
}

