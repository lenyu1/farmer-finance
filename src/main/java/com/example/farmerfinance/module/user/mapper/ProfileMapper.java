package com.example.farmerfinance.module.user.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 个人主页用的跨表统计与读写。
 * 单独放一个 mapper，避免 user 模块去依赖商品、订单、评论、融资、预约等模块的 Mapper；
 * 除主页评价的写入与软删除外，其余都是只读查询。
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
     * 该用户商品收到的评价：平均分 + 条数（target_type = PRODUCT）
     */
    Map<String, Object> selectReviewSummary(@Param("userId") String userId);

    /**
     * 最近几条商品评价，带评论人昵称、身份与商品名
     */
    List<Map<String, Object>> selectRecentReviews(@Param("userId") String userId,
                                                  @Param("limit") int limit);

    /**
     * 专家发布的文章统计：已发布文章数 + 阅读量总和
     */
    Map<String, Object> selectExpertArticleStats(@Param("userId") String userId);

    // ------------------------------------------------------------------
    // 待办
    // ------------------------------------------------------------------

    /**
     * 农户待发货订单数（order_status = 1 已付款待发货）
     */
    int countSellerToShip(@Param("userId") String userId);

    /**
     * 买家待收货订单数（order_status = 2 已发货）
     */
    int countBuyerToReceive(@Param("userId") String userId);

    /**
     * 未读消息数（收件方视角）
     */
    int countUnreadMessage(@Param("userId") String userId);

    // ------------------------------------------------------------------
    // 投资方：采购需求
    // ------------------------------------------------------------------

    /**
     * 该投资方已过审的采购需求，进行中的排在前面
     */
    List<Map<String, Object>> selectDemands(@Param("userId") String userId,
                                            @Param("limit") int limit);

    /**
     * 采购需求汇总：已发布总数、进行中、已匹配
     */
    Map<String, Object> selectDemandStats(@Param("userId") String userId);

    // ------------------------------------------------------------------
    // 资金方：融资审核与放款
    // ------------------------------------------------------------------

    /**
     * 资金方经营指标：待审、待放款、本年放款、在贷余额、逾期、服务农户、放款时效、通过率
     */
    Map<String, Object> selectFunderStats(@Param("userId") String userId);

    /**
     * 待审融资申请队列，等得最久的排最前
     */
    List<Map<String, Object>> selectPendingFinance(@Param("userId") String userId,
                                                   @Param("limit") int limit);

    // ------------------------------------------------------------------
    // 专家：预约与文章
    // ------------------------------------------------------------------

    /**
     * 预约汇总：待确认、本周已排、累计已完成
     */
    Map<String, Object> selectExpertAppointStats(@Param("userId") String userId,
                                                 @Param("weekStart") LocalDateTime weekStart,
                                                 @Param("weekEnd") LocalDateTime weekEnd);

    /**
     * 专家收到的预约（待确认 / 已确认 / 已完成），按预约时间正序
     */
    List<Map<String, Object>> selectExpertAppoints(@Param("userId") String userId,
                                                   @Param("from") LocalDateTime from,
                                                   @Param("limit") int limit);

    /**
     * 专家已发布文章列表
     */
    List<Map<String, Object>> selectExpertArticles(@Param("userId") String userId,
                                                   @Param("limit") int limit);

    // ------------------------------------------------------------------
    // 主页评价（target_type = USER，直接挂在个人主页上）
    // ------------------------------------------------------------------

    /**
     * 主页评价汇总：平均分 + 条数
     */
    Map<String, Object> selectProfileReviewSummary(@Param("userId") String userId);

    /**
     * 最近几条主页评价
     */
    List<Map<String, Object>> selectProfileReviews(@Param("userId") String userId,
                                                   @Param("limit") int limit);

    /**
     * 今天该用户对某个人已经发出的评价条数，用于「每天 2 条」限制
     */
    int countTodayProfileComment(@Param("fromId") String fromId,
                                 @Param("targetId") String targetId);

    /**
     * 写一条主页评价
     */
    int insertProfileComment(@Param("id") String id,
                             @Param("fromId") String fromId,
                             @Param("targetId") String targetId,
                             @Param("content") String content,
                             @Param("score") Integer score);

    /**
     * 管理员软删除一条评价：status 置 0，记录删除人与时间
     */
    int softDeleteComment(@Param("id") String id,
                          @Param("adminId") String adminId);

    /**
     * 查一条评价的归属，删除前校验用
     */
    Map<String, Object> selectCommentById(@Param("id") String id);

    // ------------------------------------------------------------------
    // 管理员
    // ------------------------------------------------------------------

    /**
     * 待审文章数（草稿）
     */
    int countPendingKnowledge();

    /**
     * 待审商品数
     */
    int countPendingProduct();

    /**
     * 待审需求数
     */
    int countPendingDemand();

    /**
     * 各身份用户数
     */
    List<Map<String, Object>> selectRoleCounts();

    /**
     * 平台用户总数
     */
    int countAllUsers();
}
