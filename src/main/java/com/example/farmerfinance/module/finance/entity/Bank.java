package com.example.farmerfinance.module.finance.entity;

import java.time.LocalDateTime;

/**
 * 银行表 bank
 *
 * 银行字典：平台合作的可放款银行，资金方从中选择自己代理的银行。
 */
public class Bank {

    /** 银行ID */
    private String id;

    /** 银行名称 */
    private String bankName;

    /** 创建时间 */
    private LocalDateTime createdAt;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getBankName() {
        return bankName;
    }

    public void setBankName(String bankName) {
        this.bankName = bankName;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
