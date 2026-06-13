/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.data.gateway;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;

import cn.tsquant.invest.util.kronos.config.KronosConfig;
import cn.tsquant.invest.util.kronos.data.DataService;
import cn.tsquant.invest.util.kronos.data.bo.FuturesInfo;
import cn.tsquant.invest.util.kronos.data.bo.KLine;

/**
 * 统一数据网关客户端. <br/>
 * 
 * 从 quant-data-gateway HTTP 接口获取数据
 * 
 * <br/>
 * Date: 2026/06/10<br/>
 * @author liebin.zheng
 */
public class GatewayDataService implements DataService {
    
    private final String baseUrl;
    
    public GatewayDataService() {
        this.baseUrl = KronosConfig.DATA_GATEWAY_BASE_URL;
    }
    
    // ==================== K线数据 ====================
    
    /**
     * 获取 K 线数据
     */
    @Override
    public List<KLine> getKlines(String code, LocalDate startDate, LocalDate endDate, boolean adjustForward) {
        // TODO: 实现 HTTP 调用
        // GET {baseUrl}/api/klines?code={code}&start={startDate}&end={endDate}
        throw new UnsupportedOperationException("待实现");
    }
    
    // ==================== 名称映射 ====================
    
    /**
     * 获取股票名称
     */
    @Override
    public String getStockName(String code) {
        // TODO: 实现 HTTP 调用
        throw new UnsupportedOperationException("待实现");
    }
    
    /**
     * 获取基金名称
     */
    @Override
    public String getFundName(String code) {
        throw new UnsupportedOperationException("待实现");
    }
    
    /**
     * 获取指数名称
     */
    @Override
    public String getIndexName(String code) {
    	throw new UnsupportedOperationException("待实现");
    }
    
	@Override
	public String getFuturesNameByVariety(String variety) {
		throw new UnsupportedOperationException("待实现");
	}

	@Override
	public String getFuturesExchangeByVariety(String variety) {
		throw new UnsupportedOperationException("待实现");
	}

	/**
     * 获取期货品种信息
     */
	@Override
	public FuturesInfo getFuturesInfoByVariety(String variety) {
		throw new UnsupportedOperationException("待实现");
	}
	
    
    // ==================== 交易日历 ====================
    
    /**
     * 获取节假日列表
     */
	@Override
    public Set<String> getHolidays() {
        throw new UnsupportedOperationException("待实现");
    }
    
    // ==================== 最后交易日数据 ====================
    
    /**
     * 获取指定代码的最后交易日数据
     */
	@Override
    public Map<String, String> getInstrumentLastDayData(String code) {
        // TODO: 实现 HTTP 调用
        // GET {baseUrl}/api/last-day?code={code}
        throw new UnsupportedOperationException("待实现");
    }
    
    /**
     * 获取热门股票
     */
	@Override
    public List<Map<String, String>> getHotStocks(int topN) {
        // TODO: 实现 HTTP 调用
        // GET {baseUrl}/api/hot-stocks?topN={topN}
        throw new UnsupportedOperationException("待实现");
    }
    
    /**
     * 获取热门基金
     */
	@Override
    public List<Map<String, String>> getHotFunds(int topN) {
        throw new UnsupportedOperationException("待实现");
    }
    
    /**
     * 获取热门期货
     */
	@Override
    public List<Map<String, String>> getHotFutures(int topN) {
        throw new UnsupportedOperationException("待实现");
    }
    
    /**
     * 获取热门指数
     */
	@Override
    public List<Map<String, String>> getHotIndexes(int topN) {
        throw new UnsupportedOperationException("待实现");
    }
    
    /**
     * 获取期货指数合约
     */
	@Override
    public List<Map<String, String>> getFuturesIndexes(int topN) {
        throw new UnsupportedOperationException("待实现");
    }
    
    /**
     * 获取期货品种统计
     */
	@Override
    public Map<String, Map<String, Object>> getFuturesInfo() {
        throw new UnsupportedOperationException("待实现");
    }
    
    /**
     * 获取综合热门股票
     */
	@Override
    public List<Map<String, String>> getHotStocksComprehensive(int topN) {
        throw new UnsupportedOperationException("待实现");
    }

	@Override
	public Map<String, String> getInstrumentLastDayData(String code, String exchange) {
		throw new UnsupportedOperationException("待实现");
	}

	@Override
	public Map<String, Map<String, String>> getInstrumentLastDayDataBatch(List<String> codes) {
		throw new UnsupportedOperationException("待实现");
	}

	@Override
	public String getNameByCode(String code) {
		throw new UnsupportedOperationException("待实现");
	}

}