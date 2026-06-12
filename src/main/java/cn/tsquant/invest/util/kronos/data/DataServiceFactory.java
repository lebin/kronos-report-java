/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.data;

import cn.tsquant.invest.util.kronos.config.KronosConfig;
import cn.tsquant.invest.util.kronos.data.gateway.GatewayDataService;
import cn.tsquant.invest.util.kronos.data.local.LocalDataService;

/**
 * 数据提供者工厂. <br/>
 * 
 * 根据配置自动选择数据提供者（本地文件 / HTTP 网关）
 * 
 * <br/>
 * Date: 2026/06/10<br/>
 * @author liebin.zheng
 */
public class DataServiceFactory {
    
    private static volatile DataService instance;
    
    private DataServiceFactory() {}
    
    /**
     * 获取数据提供者实例（单例）
     */
    public static DataService getDataService() {
        if (instance == null) {
            synchronized (DataServiceFactory.class) {
                if (instance == null) {
                    instance = createProvider();
                }
            }
        }
        return instance;
    }
    
    /**
     * 创建数据提供者
     */
    private static DataService createProvider() {
        if ("http".equalsIgnoreCase(KronosConfig.DATA_SOURCE)) {
            return new GatewayDataService();
        }
        return new LocalDataService();
    }
    
    /**
     * 重置数据提供者（用于切换数据源）
     */
    public static void reset() {
        instance = null;
    }
}