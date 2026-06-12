/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.utils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 日期工具类. <br/>
 * 
 * 提供日期格式化、K线时间转换、收盘时间判断等功能
 * 
 * <br/>
 * Date: 2026/06/10<br/>
 * @author liebin.zheng
 */
public class TradeDateUtils {
    
    private static final DateTimeFormatter YYYYMMDD = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter YYYY_MM_DD = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter YYYYMMDD_HHMMSS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    
    /** K线数据固定时间点 - 时 */
    public static final int KLINE_HOUR = 15;
    /** K线数据固定时间点 - 分 */
    public static final int KLINE_MINUTE = 15;
    /** K线数据固定时间点 - 秒 */
    public static final int KLINE_SECOND = 0;
    
    private TradeDateUtils() {}
    
    /**
     * 将日期转换为K线时间点（15:15:00）
     * 
     * @param date 日期
     * @return K线时间点
     */
    public static LocalDateTime toKlineDateTime(LocalDate date) {
        return date.atTime(KLINE_HOUR, KLINE_MINUTE, KLINE_SECOND);
    }
    
    /**
     * 解析YYYYMMDD格式的日期字符串
     * 
     * @param yyyyMmDd 日期字符串（如20260610）
     * @return LocalDate对象
     */
    public static LocalDate parseDate(String yyyyMmDd) {
        return LocalDate.parse(yyyyMmDd, YYYYMMDD);
    }
    
    /**
     * 格式化日期为yyyy-MM-dd
     * 
     * @param date LocalDate对象
     * @return 格式化后的日期字符串
     */
    public static String formatDate(LocalDate date) {
        return date.format(YYYY_MM_DD);
    }
    
    /**
     * 格式化日期时间
     * 
     * @param dateTime LocalDateTime对象
     * @return 格式化后的日期字符串（yyyy-MM-dd）
     */
    public static String formatDate(LocalDateTime dateTime) {
        return dateTime.format(YYYY_MM_DD);
    }
    
    /**
     * 格式化日期时间为yyyy-MM-dd HH:mm:ss
     * 
     * @param dateTime LocalDateTime对象
     * @return 格式化后的日期时间字符串
     */
    public static String formatDateTime(LocalDateTime dateTime) {
        return dateTime.format(YYYYMMDD_HHMMSS);
    }
    
    /**
     * 格式化日期为yyyyMMdd
     * 
     * @param date LocalDate对象
     * @return 格式化后的日期字符串
     */
    public static String formatYyyyMmDd(LocalDate date) {
        return date.format(YYYYMMDD);
    }
    
    /**
     * 格式化日期时间为yyyyMMdd
     * 
     * @param dateTime LocalDateTime对象
     * @return 格式化后的日期字符串
     */
    public static String formatYyyyMmDd(LocalDateTime dateTime) {
        return dateTime.format(YYYYMMDD);
    }
    
    /**
     * 判断当前时间是否已过收盘时间（15:15）
     * 
     * @param now 当前时间
     * @return true-已过收盘时间，false-未过收盘时间
     */
    public static boolean isAfterClose(LocalDateTime now) {
        return now.getHour() > KLINE_HOUR || 
               (now.getHour() == KLINE_HOUR && now.getMinute() >= KLINE_MINUTE);
    }
    
    /**
     * 获取N个交易日后的日期（简化版，实际应使用TradeCalendar）
     * 
     * @param date 起始日期
     * @param days 天数
     * @return N天后的日期
     */
    public static LocalDate nextTradingDay(LocalDate date, int days) {
        LocalDate result = date;
        for (int i = 0; i < days; i++) {
            result = result.plusDays(1);
        }
        return result;
    }
}