package com.example.farmerfinance.module.wallet.mapper;

import com.example.farmerfinance.module.wallet.entity.Bill;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 账号流水表 bill
 *
 * 所有金额汇总都按 trade_type 区分方向，入账 / 出账 两个字面量与数据库 ENUM 对应。
 * hideRecharge = true 表示把充值（biz_type = RECHARGE）整类排除，用于「不查看充值」的口径。
 */
@Mapper
public interface BillMapper {

    int insert(Bill bill);

    /**
     * 流水分页
     *
     * @param tradeType    入账 / 出账，空表示不限
     * @param bizType      业务类型，空表示不限
     * @param hideRecharge 是否排除充值流水
     */
    List<Bill> selectPage(@Param("userId") String userId,
                          @Param("tradeType") String tradeType,
                          @Param("bizType") String bizType,
                          @Param("startTime") LocalDateTime startTime,
                          @Param("endTime") LocalDateTime endTime,
                          @Param("hideRecharge") boolean hideRecharge,
                          @Param("offset") int offset,
                          @Param("size") int size);

    int countPage(@Param("userId") String userId,
                  @Param("tradeType") String tradeType,
                  @Param("bizType") String bizType,
                  @Param("startTime") LocalDateTime startTime,
                  @Param("endTime") LocalDateTime endTime,
                  @Param("hideRecharge") boolean hideRecharge);

    /**
     * 指定方向、指定时间段的金额合计，余额概览的四个数字用
     *
     * @param hideRecharge 是否排除充值（充值只进不出，只影响入账合计）
     */
    BigDecimal sumAmount(@Param("userId") String userId,
                         @Param("tradeType") String tradeType,
                         @Param("startTime") LocalDateTime startTime,
                         @Param("endTime") LocalDateTime endTime,
                         @Param("hideRecharge") boolean hideRecharge);

    /**
     * 近几个月按月汇总，行结构 { ym, income, outcome }
     */
    List<Map<String, Object>> selectMonthly(@Param("userId") String userId,
                                            @Param("startTime") LocalDateTime startTime,
                                            @Param("hideRecharge") boolean hideRecharge);
}
