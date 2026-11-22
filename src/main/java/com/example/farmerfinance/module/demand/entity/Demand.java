package com.example.farmerfinance.module.demand.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 需求表 demand
 *
 * 投资方（采购方）发布的农产品采购需求，作为「以销定融」的销售依据。
 * 一条需求就是一个求购意向：什么品类、要多少、能出到什么价、最晚哪天交付。
 */
public class Demand {

    /** 需求ID */
    private String id;

    /** 发布人ID，采购方或投资方，对应 user.id */
    private String userId;

    /** 需求标题 */
    private String title;

    /** 需求内容：品质、规格、交付方式等详细要求 */
    private String content;

    /** 需求品类，与 product.category 一致 */
    private String category;

    /** 需求数量，DECIMAL(10,2) */
    private BigDecimal quantity;

    /** 需求数量单位：斤/公斤/个/只/尾/棵/把/捆/袋/盒/箱/筐 */
    private String unit;

    /** 期望单价，可接受的最高单价，可空 */
    private BigDecimal expectPrice;

    /** 期望交付日期 */
    private LocalDate deadline;

    /** 0待响应/1已匹配/2已关闭 */
    private Integer status;

    /** 0待审核/1审核通过/2审核驳回 */
    private Integer auditStatus;

    /** 审核意见，驳回时填写原因 */
    private String auditRemark;

    /** 审核时间 */
    private LocalDateTime auditedAt;

    /** 发出时间 */
    private LocalDateTime createdAt;

    /* ---------------- 以下为关联 user 查出来的展示字段 ---------------- */

    /** 发布人昵称 */
    private String publisherName;

    /** 发布人手机号 */
    private String publisherPhone;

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

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public void setQuantity(BigDecimal quantity) {
        this.quantity = quantity;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public BigDecimal getExpectPrice() {
        return expectPrice;
    }

    public void setExpectPrice(BigDecimal expectPrice) {
        this.expectPrice = expectPrice;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public void setDeadline(LocalDate deadline) {
        this.deadline = deadline;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public Integer getAuditStatus() {
        return auditStatus;
    }

    public void setAuditStatus(Integer auditStatus) {
        this.auditStatus = auditStatus;
    }

    public String getAuditRemark() {
        return auditRemark;
    }

    public void setAuditRemark(String auditRemark) {
        this.auditRemark = auditRemark;
    }

    public LocalDateTime getAuditedAt() {
        return auditedAt;
    }

    public void setAuditedAt(LocalDateTime auditedAt) {
        this.auditedAt = auditedAt;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public String getPublisherName() {
        return publisherName;
    }

    public void setPublisherName(String publisherName) {
        this.publisherName = publisherName;
    }

    public String getPublisherPhone() {
        return publisherPhone;
    }

    public void setPublisherPhone(String publisherPhone) {
        this.publisherPhone = publisherPhone;
    }
}
