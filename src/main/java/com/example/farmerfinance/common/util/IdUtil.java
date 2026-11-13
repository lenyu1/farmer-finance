package com.example.farmerfinance.common.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 业务主键生成工具
 * 格式：前缀 + yyMMddHHmmss + 3 位随机数，共 16 位，不超过各表 VARCHAR(20)
 * 例：U251113130245678
 * 前缀约定：U 用户 / P 商品 / O 订单 / C 购物车
 */
public final class IdUtil {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyMMddHHmmss");

    private IdUtil() {
    }

    public static String next(String prefix) {
        int random = ThreadLocalRandom.current().nextInt(100, 1000);
        return prefix + LocalDateTime.now().format(TIME) + random;
    }
}
