/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.core;

import lombok.Builder;
import lombok.Data;
import java.util.List;

/**
 * 预测响应类. <br/>
 * 
 * 统一的预测响应格式
 * 
 * <br/>
 * Date: 2026/06/11<br/>
 * @author liebin.zheng
 */
@Data
@Builder
public class PredictResponse {
    
    /** 代码 */
    private String code;
    
    /** 名称 */
    private String name;
    
    /** 报告生成时间 */
    private String timestamp;
    
    /** 最后交易日 */
    private String lastTradeDate;
    
    /** 使用的模型标识 */
    private String model;
    
    /** 回溯窗口长度 */
    private int lookback;
    
    /** 预测步数 */
    private int predLen;
    
    /** 是否前复权 */
    private boolean adjusted;
    
    /** 预测摘要 */
    private Summary summary;
    
    /** 最近30个交易日K线 */
    private List<KLineItem> recent;
    
    /** 未来N个交易日预测K线 */
    private List<KLineItem> predicted;
    
    /**
     * 预测摘要内部类
     */
    @Data
    @Builder
    public static class Summary {
        private double currentPrice;
        private double predictedPrice;
        private double changePct;
        private String trend;
        private double low;
        private double high;
    }
    
    /**
     * K线数据项内部类（字段缩写）
     */
    @Data
    @Builder
    public static class KLineItem {
        private String d;  // date
        private double o;  // open
        private double h;  // high
        private double l;  // low
        private double c;  // close
        private long v;    // volume
        private double a;  // amount
    }
}