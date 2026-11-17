package com.example.farmerfinance.module.product.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 商品表 product
 */
public class Product {

    /** 商品ID，发布时由系统生成 */
    private String id;

    /** 发布人ID，对应 user.id */
    private String userId;

    /** 商品名称 */
    private String name;

    /** 品类：粮食/蔬菜/水果/禽畜/水产 */
    private String category;

    /** 销售单价，元/单位 */
    private BigDecimal price;

    /** 计价与库存单位，如 斤/箱/个 */
    private String unit;

    /** 库存数量，单位同 unit */
    private Integer stock;

    /** 累计浏览量，进入详情页加一，首页卡片与详情页展示 */
    private Integer viewCount;

    /** 商品描述 */
    private String productDetail;

    /** 0待审核 / 1审核通过 / 2审核驳回 */
    private Integer auditStatus;

    /** 1在售 / 0已下架 */
    private Integer status;

    /** 上架时间，列表按它倒序 */
    private LocalDateTime listedAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;

    /** 审核意见，驳回时填写的原因 */
    private String auditRemark;

    /** 审核时间 */
    private LocalDateTime auditedAt;

    /** 封面图相对路径，不在 product 表里，查询时由子查询带出 */
    private String cover;

    /** 发布人昵称，不在 product 表里，后台列表关联 user 表带出 */
    private String farmerName;

    /** 发布人手机号，后台列表展示用 */
    private String farmerPhone;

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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public Integer getStock() {
        return stock;
    }

    public void setStock(Integer stock) {
        this.stock = stock;
    }

    public Integer getViewCount() {
        return viewCount;
    }

    public void setViewCount(Integer viewCount) {
        this.viewCount = viewCount;
    }

    public String getProductDetail() {
        return productDetail;
    }

    public void setProductDetail(String productDetail) {
        this.productDetail = productDetail;
    }

    public Integer getAuditStatus() {
        return auditStatus;
    }

    public void setAuditStatus(Integer auditStatus) {
        this.auditStatus = auditStatus;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public LocalDateTime getListedAt() {
        return listedAt;
    }

    public void setListedAt(LocalDateTime listedAt) {
        this.listedAt = listedAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getCover() {
        return cover;
    }

    public void setCover(String cover) {
        this.cover = cover;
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

    public String getFarmerName() {
        return farmerName;
    }

    public void setFarmerName(String farmerName) {
        this.farmerName = farmerName;
    }

    public String getFarmerPhone() {
        return farmerPhone;
    }

    public void setFarmerPhone(String farmerPhone) {
        this.farmerPhone = farmerPhone;
    }
}
