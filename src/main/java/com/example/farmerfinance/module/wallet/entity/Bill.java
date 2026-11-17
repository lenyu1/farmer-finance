package com.example.farmerfinance.module.wallet.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 账号流水表 bill
 *
 * amount 恒为正数，方向由 tradeType（入账 / 出账）决定；
 * balanceAfter 记下这笔之后的余额，流水列表右侧那列直接显示它，不用前端累加。
 */
public class Bill {

    private String id;

    private String userId;

    /** 入账 / 出账 */
    private String tradeType;

    /** 交易金额，恒为正数 */
    private BigDecimal amount;

    /** 交易后余额 */
    private BigDecimal balanceAfter;

    /** ORDER 订单 / LOAN 放款 / REPAY 还款 / RECHARGE 充值 / WITHDRAW 提现 */
    private String bizType;

    /** 关联业务ID，如订单ID */
    private String relatedId;

    private String remark;

    private LocalDateTime createdAt;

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

    public String getTradeType() {
        return tradeType;
    }

    public void setTradeType(String tradeType) {
        this.tradeType = tradeType;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public BigDecimal getBalanceAfter() {
        return balanceAfter;
    }

    public void setBalanceAfter(BigDecimal balanceAfter) {
        this.balanceAfter = balanceAfter;
    }

    public String getBizType() {
        return bizType;
    }

    public void setBizType(String bizType) {
        this.bizType = bizType;
    }

    public String getRelatedId() {
        return relatedId;
    }

    public void setRelatedId(String relatedId) {
        this.relatedId = relatedId;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
