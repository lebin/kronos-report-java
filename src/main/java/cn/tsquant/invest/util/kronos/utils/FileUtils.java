/*
 * SPDX-License-Identifier: AGPL-3.0-only
 * Copyright (C) 2026 Kronos-Report Contributors
 */
package cn.tsquant.invest.util.kronos.utils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 文件工具类. <br/>
 * 
 * 提供文件存在性检查、目录创建、文件读写等功能
 * 
 * <br/>
 * Date: 2026/06/10<br/>
 * @author liebin.zheng
 */
public class FileUtils {
    
    private FileUtils() {}
    
    /**
     * 判断文件或目录是否存在
     * 
     * @param path 路径
     * @return true-存在，false-不存在
     */
    public static boolean exists(Path path) {
        return Files.exists(path);
    }
    
    /**
     * 确保目录存在，不存在则创建
     * 
     * @param dir 目录路径
     * @throws IOException IO异常
     */
    public static void ensureDirectory(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            Files.createDirectories(dir);
        }
    }
    
    /**
     * 列出目录下指定后缀的文件
     * 
     * @param dir 目录路径
     * @param suffix 文件后缀（如".csv"）
     * @return 文件路径列表
     * @throws IOException IO异常
     */
    public static List<Path> listFiles(Path dir, String suffix) throws IOException {
        try (Stream<Path> stream = Files.list(dir)) {
            return stream.filter(p -> p.toString().endsWith(suffix))
                         .collect(Collectors.toList());
        }
    }
    
    /**
     * 读取文件全部内容为字符串
     * 
     * @param path 文件路径
     * @return 文件内容
     * @throws IOException IO异常
     */
    public static String readAllText(Path path) throws IOException {
        return Files.readString(path);
    }
    
    /**
     * 将字符串写入文件
     * 
     * @param path 文件路径
     * @param content 文件内容
     * @throws IOException IO异常
     */
    public static void writeText(Path path, String content) throws IOException {
        ensureDirectory(path.getParent());
        Files.writeString(path, content);
    }
}