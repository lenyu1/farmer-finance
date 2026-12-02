package com.example.farmerfinance.module.user.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 个人主页用的跨表统计。
 * 单独放一个 mapper，避免 user 模块去依赖商品、订单、评论三个模块的 Mapper；
 * 这里全是只读查询，不写库。
 */
@Mapper
public interface ProfileMapper {

    /**
     * 在售商品数（已上架且审核通过）
     */
    int countOnSale(@Param("userId") String userId);

    /**
     * 在售商品列表，取最近上架的几条
     */
    List<Map<String, Object>> selectOnSaleProducts(@Param("userId") String userId,
                                                   @Param("limit") int limit);

    /**
     * 作为卖家的成交统计：已完成单数、成交金额、已付款单数
     */
    Map<String, Object> selectSellStats(@Param("userId") String userId);

    /**
     * 作为买家的采购统计：有效单数、采购金额
     */
    Map<String, Object> selectBuyStats(@Param("userId") String userId);

    /**
     * 该用户商品收到的评价：平均分 + 条数
     */
    Map<String, Object> selectReviewSummary(@Param("userId") String userId);

    /**
     * 专家发布的文章统计：已发布文章数 + 阅读量总和
     */
    Map<String, Object> selectExpertArticleStats(@Param("userId") String userId);

    /**
     * 最近几条评价，带评论人昵称、身份与商品名
     */
    List<Map<String, Object>> selectRecentReviews(@Param("userId") String userId,
                                                  @Param("limit") int limit);
}
