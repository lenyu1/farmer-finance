package com.example.farmerfinance.module.order.mapper;

import com.example.farmerfinance.module.order.entity.Order;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 订单表 order
 *
 * 「我买到的」按 buyer_id 查，「我卖出的」按 seller_id 查，两个视角共用同一套条件，
 * 用 sell 开关切列名，避免写两套几乎一样的 SQL。
 */
@Mapper
public interface OrderMapper {

    /**
     * 下单，一单一商品
     */
    int insert(Order order);

    /**
     * 按主键查，带买卖双方昵称与商品封面
     */
    Order selectById(@Param("id") String id);

    /**
     * 订单分页列表
     *
     * @param sell       true=我卖出的（seller_id），false=我买到的（buyer_id）
     * @param status     订单状态，空表示全部
     * @param startTime  下单时间下界（含）
     * @param endTime    下单时间上界（不含）
     */
    List<Order> selectPage(@Param("userId") String userId,
                           @Param("sell") boolean sell,
                           @Param("status") Integer status,
                           @Param("startTime") LocalDateTime startTime,
                           @Param("endTime") LocalDateTime endTime,
                           @Param("offset") int offset,
                           @Param("size") int size);

    /**
     * 同条件下的总条数，分页用
     */
    int countPage(@Param("userId") String userId,
                  @Param("sell") boolean sell,
                  @Param("status") Integer status,
                  @Param("startTime") LocalDateTime startTime,
                  @Param("endTime") LocalDateTime endTime);

    /**
     * 各状态订单数，顶部标签上的数字用；不按 status 过滤，只受买卖视角和日期范围影响
     */
    List<Map<String, Object>> countByStatus(@Param("userId") String userId,
                                            @Param("sell") boolean sell,
                                            @Param("startTime") LocalDateTime startTime,
                                            @Param("endTime") LocalDateTime endTime);

    /**
     * 已付款订单的金额合计（待发货、已发货、已完成），结算栏用
     */
    BigDecimal sumPaidAmount(@Param("userId") String userId,
                             @Param("sell") boolean sell,
                             @Param("startTime") LocalDateTime startTime,
                             @Param("endTime") LocalDateTime endTime);

    /**
     * 卖家待结算金额：已付款但还没完成的订单（待发货 + 已发货），钱包页「待结算」用
     */
    BigDecimal sumPendingSettle(@Param("sellerId") String sellerId);

    /**
     * 统计某个商品被多少订单引用
     *
     * order.fk_order_product 是 ON DELETE RESTRICT，商品一旦被下单就不能物理删除，
     * 删商品前先用这个方法探一下，好给出业务提示而不是抛外键异常。
     */
    int countByProductId(@Param("productId") String productId);

    /**
     * 改状态，带上原状态条件，防止并发下重复推进
     */
    int updateStatus(@Param("id") String id,
                     @Param("fromStatus") Integer fromStatus,
                     @Param("status") Integer status,
                     @Param("payStatus") Integer payStatus,
                     @Param("shippedAt") LocalDateTime shippedAt,
                     @Param("finishedAt") LocalDateTime finishedAt);
}
