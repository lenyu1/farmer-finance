package com.example.farmerfinance.module.stats.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 数据看板的聚合查询，只读，不落任何实体。
 *
 * 所有查询返回 List&lt;Map&gt;，字段名由 SQL 别名决定，Service 层统一组装成看板数据结构，
 * 避免为看板单开一堆 DTO。
 */
@Mapper
public interface StatsMapper {

    /**
     * 平台总览：注册用户数、在售商品数、订单数、成交金额、放款总额
     */
    Map<String, Object> platformOverview();

    /**
     * 平台各身份人数：[{role, cnt}]
     */
    List<Map<String, Object>> roleDistribution();

    /**
     * 平台用户增长趋势：近 N 天每天的新注册数 [{day, cnt}]，缺的日期补 0（Service 层补）
     */
    List<Map<String, Object>> userGrowth(@Param("start") LocalDateTime start);

    /**
     * 农户经营概览：累计销量、成交金额、在售商品数、待发货订单数、累计浏览量
     */
    Map<String, Object> farmerOverview(@Param("userId") String userId);

    /**
     * 交易概览（销售/进货通用）：总金额、订单数、总件数、待处理数
     * @param direction 买卖方向：sale 按 seller_id（卖出）、purchase 按 buyer_id（买入）
     */
    Map<String, Object> dealOverview(@Param("direction") String direction,
                                     @Param("userId") String userId);

    /**
     * 投资方采购概览：累计采购金额、采购订单数、已发布需求数、待收货订单数
     */
    Map<String, Object> investorOverview(@Param("userId") String userId);

    /**
     * 资金方放款概览：累计放款额、放款笔数、待审申请数、已回收本金
     */
    Map<String, Object> funderOverview(@Param("userId") String userId);

    /**
     * 管理员待办：待审商品数、待审需求数、待审融资申请数
     */
    Map<String, Object> adminTodo();

    /**
     * 专家知识概览：已发布文章数、累计阅读量、待确认预约数
     */
    Map<String, Object> expertOverview(@Param("userId") String userId);

    /**
     * 成交趋势：近 N 天每天的成交额与订单数 [{day, amount, cnt}]
     * @param direction 买卖方向：sale 按 seller_id（卖出）、purchase 按 buyer_id（买入）
     */
    List<Map<String, Object>> salesTrend(@Param("start") LocalDateTime start,
                                         @Param("direction") String direction,
                                         @Param("userId") String userId);

    /**
     * 品类销量占比：[{category, cnt}]
     * @param direction 买卖方向：sale / purchase
     */
    List<Map<String, Object>> categorySales(@Param("direction") String direction,
                                            @Param("userId") String userId);

    /**
     * 商品销量排行 Top N：[{name, category, cnt, amount}]
     * @param direction 买卖方向：sale / purchase
     */
    List<Map<String, Object>> productRank(@Param("direction") String direction,
                                          @Param("userId") String userId,
                                          @Param("limit") int limit);

    /**
     * 库存预警：农户在售且库存低于阈值的商品 [{name, category, unit, stock}]
     */
    List<Map<String, Object>> lowStock(@Param("userId") String userId,
                                       @Param("threshold") int threshold);

    /**
     * 融资状态分布：[{status, cnt, amount}]，资金方看全部，农户看自己的
     */
    List<Map<String, Object>> financeStatus(@Param("role") String role,
                                            @Param("userId") String userId);
}
