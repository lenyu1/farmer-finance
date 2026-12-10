package com.example.farmerfinance.module.finance.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 融资还款明细表 finance_repay
 *
 * 一次还款写入一条：还了多少、属于提前 / 按期 / 逾期、还款当时的应还日期与逾期天数。
 * 汇总口径：同一 apply_id 的 amount 之和，应等于 finance_record.repay_amount。
 */
public class FinanceRepay {

    /** 还款记录ID */
    private String id;

    /** 融资申请ID，对应 finance_apply.id */
    private String applyId;

    /** 放款记录ID，对应 finance_record.id，可为空 */
    private String recordId;

    /** 还款人（农户）ID */
    private String payerId;

    /** 收款人（资金方）ID */
    private String payeeId;

    /** 本次还款金额 */
    private BigDecimal amount;

    /** 0提前还款/1按期还款/2逾期还款 */
    private Integer repayKind;

    /** 还款时的应还日期快照 */
    private LocalDate dueDate;

    /** 还款时已逾期天数，0 表示未逾期 */
    private Integer overdueDays;

    /** 还款时间 */
    private LocalDateTime paidAt;

    /** 备注 */
    private String remark;

    /** 还款性质文案：提前还款 / 按期还款 / 逾期还款 */
    public String getRepayKindText() {
        if (repayKind == null) {
            return "";
        }
        if (repayKind == 0) {
            return "提前还款";
        }
        if (repayKind == 2) {
            return "逾期还款";
        }
        return "按期还款";
    }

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

    public String getRecordId() {
        return recordId;
    }

    public void setRecordId(String recordId) {
        this.recordId = recordId;
    }

    public String getPayerId() {
        return payerId;
    }

    public void setPayerId(String payerId) {
        this.payerId = payerId;
    }

    public String getPayeeId() {
        return payeeId;
    }

    public void setPayeeId(String payeeId) {
        this.payeeId = payeeId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public Integer getRepayKind() {
        return repayKind;
    }

    public void setRepayKind(Integer repayKind) {
        this.repayKind = repayKind;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public Integer getOverdueDays() {
        return overdueDays;
    }

    public void setOverdueDays(Integer overdueDays) {
        this.overdueDays = overdueDays;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(LocalDateTime paidAt) {
        this.paidAt = paidAt;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }
}
