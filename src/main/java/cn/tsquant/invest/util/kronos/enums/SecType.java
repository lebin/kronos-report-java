/**
 * Project Name: tsquant-base-api
 * File Name: SecType.java
 * Package Name: cn.tsquant.constant
 * Date: 2022/07/31 18:31:34 +0800
 * Copyright (c) 2022-2023,  LIEBIN ZHENG All Rights Reserved.
 *
 */

package cn.tsquant.invest.util.kronos.enums;

/**
 * ClassName: SecType <br/>
 * Description: 证券类型. <br/>
 * Date: 2022/07/31 18:31:34 <br/>
 *
 * @author ZhengLieBin
 */
public enum SecType {
    
    /**
     * 期货合约future
     */
    f("期货", "future"),
    /**
     * 股票stock
     */
    s("股票", "stock"),
    /**
     * 基金fund
     */
    d("基金", "fund"),
    /**
     * 指数index
     */
    i("指数", "index"),
    /**
     * 期权Option
     */
    o("期权", "option");
    
	SecType(String nameCn, String nameEn) {
        this.nameEn = nameEn;
        this.nameCn = nameCn;
        
    }
    
    private String nameCn;
    private String nameEn;
    
	public String getNameCn() {
		return nameCn;
	}
	public String getNameEn() {
		return nameEn;
	}
	
	public static SecType getByEnName(String nameEn) {
		for(SecType e : SecType.values()) {
			if(e.getNameEn().equalsIgnoreCase(nameEn)) {
				return e;
			}
		}
		return null;
	}

}

