package com.example.farmerfinance.module.finance.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 融资记录表 finance_record
 *
 * 资金方放款后留下的一条放款记录：哪笔申请、放了多少、何时放、已还多少。
 */
public class FinanceRecord {

    /** 记录ID */
    private String id;

    /** 融资申请ID，对应 finance_apply.id */
    private String applyId;

    /** 放款方ID，资金方 FUNDER 的 user.id */
    private String investorId;

    /** 放款金额 */
    private BigDecimal amount;

    /** 是否同意认投：是/否 */
    private String isAgree;

    /** 放款时间 */
    private LocalDateTime lendTime;

    /** 已还金额 */
    private BigDecimal repayAmount;

    /** 0未还款/1部分还款/2已还清/3已逾期 */
    private Integer repayStatus;

    /** 结清时间，剩余应还为 0 时写入，为空表示未结清 */
    private LocalDateTime settledAt;

    /** 记录时间 */
    private LocalDateTime createdAt;

    /** 说明 */
    private String remark;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getApplyId() {
        return applyId;
    }

    public void setApplyId(String applyId) {
        this.applyId = applyId;
    }

    public String getInvestorId() {
        return investorId;
    }

    public void setInvestorId(String investorId) {
        this.investorId = investorId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getIsAgree() {
        return isAgree;
    }

    public void setIsAgree(String isAgree) {
        this.isAgree = isAgree;
    }

    public LocalDateTime getLendTime() {
        return lendTime;
    }

    public void setLendTime(LocalDateTime lendTime) {
        this.lendTime = lendTime;
    }

    public BigDecimal getRepayAmount() {
        return repayAmount;
    }

    public void setRepayAmount(BigDecimal repayAmount) {
        this.repayAmount = repayAmount;
    }

    public Integer getRepayStatus() {
        return repayStatus;
    }

    public void setRepayStatus(Integer repayStatus) {
        this.repayStatus = repayStatus;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public LocalDateTime getSettledAt() {
        return settledAt;
    }

    public void setSettledAt(LocalDateTime settledAt) {
        this.settledAt = settledAt;
    }
}
