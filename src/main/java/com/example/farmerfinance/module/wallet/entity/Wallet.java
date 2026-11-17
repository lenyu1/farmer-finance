package com.example.farmerfinance.module.wallet.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 钱包表 wallet，一人一个钱包，首次访问时自动创建
 */
public class Wallet {

    private String id;

    private String userId;

    /** 可用余额 */
    private BigDecimal balance;

    /** 冻结金额，目前没有冻结场景，先留字段 */
    private BigDecimal frozenAmount;

    /** 支付密码，为空表示未设置，提现时不做校验 */
    private String payPassword;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public void setBalance(BigDecimal balance) {
        this.balance = balance;
    }

    public BigDecimal getFrozenAmount() {
        return frozenAmount;
    }

    public void setFrozenAmount(BigDecimal frozenAmount) {
        this.frozenAmount = frozenAmount;
    }

    public String getPayPassword() {
        return payPassword;
    }

    public void setPayPassword(String payPassword) {
        this.payPassword = payPassword;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
