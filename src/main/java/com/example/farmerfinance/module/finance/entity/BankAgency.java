package com.example.farmerfinance.module.finance.entity;

import java.time.LocalDateTime;

/**
 * 银行代理表 bank_agency
 *
 * 资金方（FUNDER）代理哪家银行：一行 = 一个资金方代理一家银行。
 * 用于资金方首次进入融资审核页时弹窗选择自己代理的银行。
 */
public class BankAgency {

    /** 代理关系ID */
    private String id;

    /** 代理人ID，资金方 FUNDER 的 user.id */
    private String agentId;

    /** 银行ID，外键指向 bank.id */
    private String bankId;

    /** 建立代理关系时间 */
    private LocalDateTime createdAt;

    /** 银行名称，关联 bank 表带出，展示用 */
    private String bankName;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getAgentId() {
        return agentId;
    }

    public void setAgentId(String agentId) {
        this.agentId = agentId;
    }

    public String getBankId() {
        return bankId;
    }

    public void setBankId(String bankId) {
        this.bankId = bankId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getBankName() {
        return bankName;
    }

    public void setBankName(String bankName) {
        this.bankName = bankName;
    }
}
