/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.config;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;
import java.util.Set;

/**
 * Kronos-Report 全局配置类. <br/>
 * 
 * <br/>
 * Date: 2026/06/10<br/>
 * @author liebin.zheng
 */
public class KronosConfig {
    
    // ==================== 数据来源配置 ====================
    /** 数据来源类型: local / http */
    public static final String DATA_SOURCE = "local";  // local 或 http
    
    /** 统一数据网关地址 */
    public static final String DATA_GATEWAY_HOST = "http://localhost";
    public static final int DATA_GATEWAY_PORT = 13666;
    public static final String DATA_GATEWAY_BASE_URL = DATA_GATEWAY_HOST + ":" + DATA_GATEWAY_PORT;
    
    // ==================== 数据根目录（本地模式） ====================
    public static final Path DATA_ROOT = Paths.get("/home/liebin/dev/data/code/d/");
    public static final Path LAST_DATA_ROOT = Paths.get("/home/liebin/dev/data/last");
    public static final Path HOLIDAY_FILE = Paths.get("/home/liebin/dev/data/holiday_list.txt");
    
    // ==================== 映射文件路径（本地模式） ====================
    public static final Path FUTURE_CODES_FILE = Paths.get("/home/liebin/dev/data/base/future_codes.csv");
    public static final Path STOCK_CODES_FILE = Paths.get("/home/liebin/dev/data/base/stock_codes.csv");
    public static final Path FUND_CODES_FILE = Paths.get("/home/liebin/dev/data/base/fund_codes.csv");
    public static final Path INDEX_CODES_FILE = Paths.get("/home/liebin/dev/data/base/zscodes.csv");
    
    // ==================== 交易所文件映射 ====================
    public static final Map<String, String> EXCHANGE_FILES = Map.of(
        "bse", "lk_bse_d.csv",
        "sse", "lk_sse_d.csv",
        "szse", "lk_szse_d.csv",
        "shfe", "lk_shfe_d.csv",
        "dce", "lk_dce_d.csv",
        "czce", "lk_czce_d.csv",
        "cffex", "lk_cffex_d.csv",
        "ine", "lk_ine_d.csv",
        "gfex", "lk_gfex_d.csv",
        "idx", "lk_idx_d.csv"
    );
    
    // ==================== 品种类型识别规则 ====================
    public static final Map<String, AssetTypeRule> ASSET_TYPE_RULES = Map.of(
        "stock", new AssetTypeRule(Set.of("bse", "sse", "szse"), "^\\d{6}$"),
        "fund", new AssetTypeRule(Set.of("sse", "szse"), "^[15]\\d{5}$"),
        "futures", new AssetTypeRule(Set.of("shfe", "dce", "czce", "cffex", "ine", "gfex"), "^[A-Za-z]+(?!00$)\\d{2,4}$"),
        "index", new AssetTypeRule(Set.of("idx"), "^zs_\\d{6}$")
    );
    
    public static final String FUTURES_INDEX_PATTERN = "^[A-Za-z]+00$";
    
    // ==================== 交易所配置 ====================
    public static final Map<String, String> EXCHANGE_NAMES = Map.of(
        "shfe", "上海期货交易所",
        "dce", "大连商品交易所",
        "czce", "郑州商品交易所",
        "cffex", "中国金融期货交易所",
        "ine", "上海国际能源交易中心",
        "gfex", "广州期货交易所",
        "sse", "上海证券交易所",
        "szse", "深圳证券交易所",
        "bse", "北京证券交易所",
        "idx", "指数中心"
    );
    
    // ==================== 代码前缀映射 ====================
    public static final Map<Character, String> STOCK_PREFIX_TO_EXCHANGE = Map.of(
        '0', "szse", '3', "szse", '6', "sse", '9', "bse"
    );
    
    public static final Map<Character, String> FUND_PREFIX_TO_EXCHANGE = Map.of(
        '5', "sse", '1', "szse", '8', "bse"
    );
    
    // ==================== 报告根目录 ====================
    public static final Path REPORT_ROOT = Paths.get("/home/liebin/dev/data/report/AI预测");
    
    // ==================== 报告根目录 ====================
    public static final Path BRIEFING_ROOT = Paths.get("/home/liebin/dev/data/report/AI简报");
    
    // ==================== 模型推理配置 ====================
    /** 是否优先使用 HTTP 方式（否则优先使用本地引擎） */
    public static final boolean USE_HTTP_FIRST = true;
    
    /** HTTP 模型服务地址 */
    public static final String MODEL_HTTP_HOST = "http://localhost";
    
    /** HTTP 模型服务端口 */
    public static final int MODEL_HTTP_PORT = 16888;
    
    /** HTTP 模型服务端点 */
    public static final String MODEL_HTTP_ENDPOINT = "/predict";
    
    /** HTTP 连接超时（毫秒） */
    public static final int HTTP_CONNECT_TIMEOUT = 5000;
    
    /** HTTP 读取超时（毫秒） */
    public static final int HTTP_READ_TIMEOUT = 30000;
    
    /** ONNX & DJL 模型文件根目录 */
    public static final String MODEL_DIR = "/home/liebin/dev/models";
    
//    /** ONNX 模型文件路径 */
//    public static final String ONNX_MODEL_PATH = "/path/to/model.onnx";
//    
//    /** DJL 模型文件路径 */
//    public static final String DJL_MODEL_PATH = "/path/to/pytorch_model.pt";
    
    // ==================== 预测参数 ====================
    /** 默认回溯窗口长度 */
    public static final int DEFAULT_LOOKBACK = 512;
    
    /** 默认预测步数 */
    public static final int DEFAULT_PRED_LEN = 5;
    
    /** 默认温度参数 */
    public static final double DEFAULT_T = 0.6;
    
    /** 默认核采样参数 */
    public static final double DEFAULT_TOP_P = 0.8;
    
    /** 默认采样次数 */
    public static final int DEFAULT_SAMPLE_COUNT = 5;
    
    /** 默认分词器类型 */
    public static final String DEFAULT_TOKENIZER = "2k";
    
    /** 默认模型类型 */
    public static final String DEFAULT_MODEL = "mini";
    
    /** 默认设备（固定为 auto） */
    public static final String DEFAULT_DEVICE = "auto";
    
    // ==================== 期货交易所大小写规则 ====================
    public static final Set<String> FUTURES_UPPERCASE_EXCHANGES = Set.of("cffex", "czce");
    
    // ==================== 模型管理配置 ====================
    /** 最大同时加载模型数量 */
    public static final int MAX_MODELS = 3;
    
    public static class AssetTypeRule {
        public final Set<String> exchanges;
        public final String codePattern;
        public AssetTypeRule(Set<String> exchanges, String codePattern) {
            this.exchanges = exchanges;
            this.codePattern = codePattern;
        }
    }
}