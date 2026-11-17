package com.example.farmerfinance.module.wallet.mapper;

import com.example.farmerfinance.module.wallet.entity.Wallet;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;

/**
 * 钱包表 wallet
 *
 * 余额变动统一走 addBalance / deductBalance 的条件更新，不在 Java 里「先查再加」，
 * 避免同一用户并发付款时把余额算错。
 */
@Mapper
public interface WalletMapper {

    /**
     * 按用户查钱包，未创建时返回 null
     */
    Wallet selectByUserId(@Param("userId") String userId);

    /**
     * 同上并加行锁，余额变动前用它拿到最新值，用来算 balance_after
     */
    Wallet selectForUpdate(@Param("userId") String userId);

    int insert(Wallet wallet);

    /**
     * 加钱，余额不足场景不涉及
     */
    int addBalance(@Param("userId") String userId, @Param("amount") BigDecimal amount);

    /**
     * 扣钱，WHERE 里带 balance >= amount，返回 0 表示余额不够
     */
    int deductBalance(@Param("userId") String userId, @Param("amount") BigDecimal amount);

    /**
     * 设置支付密码
     */
    int updatePayPassword(@Param("userId") String userId, @Param("payPassword") String payPassword);
}
