package com.example.farmerfinance.module.finance.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 融资申请表 finance_apply
 *
 * 农户（资金需求方）发起的融资申请：要借多少钱、借多久、怎么还、干什么用。
 * 资金方审核通过后放款。
 */
public class FinanceApply {

    /** 申请ID */
    private String id;

    /** 申请单号，FIN + 日期 + 流水 */
    private String applyNo;

    /** 申请人ID，农户，对应 user.id */
    private String userId;

    /** 放款方ID，放款后写入资金方 FUNDER 的 user.id */
    private String lenderId;

    /** 申请原因 / 资金用途 */
    private String purpose;

    /** 申请金额，DECIMAL(12,2) */
    private BigDecimal amount;

    /** 核定金额，放款金额 */
    private BigDecimal approvedAmount;

    /** 融资期限，单位月 */
    private Integer termMonths;

    /** 应还日期，放款时按 放款日 + 融资期限 计算 */
    private LocalDate dueDate;

    /** 还款方式：等额本息 / 到期还本 / 按季付息 */
    private String repayType;

    /** 意向放款银行ID，外键指向 bank.id */
    private String bankId;

    /** 0待审核/1审核通过/2审核驳回/3已放款/4已还清 */
    private Integer auditStatus;

    /** 审核意见，驳回时填写原因 */
    private String auditOpinion;

    /** 申请时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;

    /* ---------------- 以下为关联 user 查出来的展示字段 ---------------- */

    /** 申请人昵称 */
    private String publisherName;

    /** 放款银行名称，关联 lender_id → bank_agency → bank 带出 */
    private String bankName;

    /* ---------------- 以下为关联 finance_record 带出的还款信息 ---------------- */

    /** 已还金额，取 finance_record.repay_amount */
    private BigDecimal repayAmount;

    /** 还款状态：0未还款/1部分还款/2已还清/3已逾期 */
    private Integer repayStatus;

    /** 结清时间，取 finance_record.settled_at */
    private LocalDateTime settledAt;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getApplyNo() {
        return applyNo;
    }

    public void setApplyNo(String applyNo) {
        this.applyNo = applyNo;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getLenderId() {
        return lenderId;
    }

    public void setLenderId(String lenderId) {
        this.lenderId = lenderId;
    }

    public String getPurpose() {
        return purpose;
    }

    public void setPurpose(String purpose) {
        this.purpose = purpose;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public BigDecimal getApprovedAmount() {
        return approvedAmount;
    }

    public void setApprovedAmount(BigDecimal approvedAmount) {
        this.approvedAmount = approvedAmount;
    }

    public Integer getTermMonths() {
        return termMonths;
    }

    public void setTermMonths(Integer termMonths) {
        this.termMonths = termMonths;
    }

    public String getRepayType() {
        return repayType;
    }

    public void setRepayType(String repayType) {
        this.repayType = repayType;
    }

    public String getBankId() {
        return bankId;
    }

    public void setBankId(String bankId) {
        this.bankId = bankId;
    }

    public Integer getAuditStatus() {
        return auditStatus;
    }

    public void setAuditStatus(Integer auditStatus) {
        this.auditStatus = auditStatus;
    }

    public String getAuditOpinion() {
        return auditOpinion;
    }

    public void setAuditOpinion(String auditOpinion) {
        this.auditOpinion = auditOpinion;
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

    public String getPublisherName() {
        return publisherName;
    }

    public void setPublisherName(String publisherName) {
        this.publisherName = publisherName;
    }

    public String getBankName() {
        return bankName;
    }

    public void setBankName(String bankName) {
        this.bankName = bankName;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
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

    public LocalDateTime getSettledAt() {
        return settledAt;
    }

    public void setSettledAt(LocalDateTime settledAt) {
        this.settledAt = settledAt;
    }
}
