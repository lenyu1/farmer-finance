package com.example.farmerfinance.module.cart.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 购物车表 cart
 *
 * 一个用户对同一件商品只会有一行（数据库唯一键 uk_cart_user_product），
 * 重复加入是把 count 累加，不是插新行。
 */
public class Cart {

    /** 购物车行ID */
    private String id;

    /** 采购方ID，对应 user.id */
    private String userId;

    /** 商品ID */
    private String productId;

    /** 采购数量，单位同 unit */
    private Integer count;

    /** 加入购物车时的单位快照，农户改单位不影响已加入的这行 */
    private String unit;

    /** 加入时的单价快照 */
    private BigDecimal unitPrice;

    /** 添加时间 */
    private LocalDateTime addedAt;

    /* ---------------- 以下为关联 product / user 查出来的展示字段 ---------------- */

    /** 商品名称 */
    private String productName;

    /** 品类 */
    private String category;

    /** 商品当前库存，用来限制数量与判断是否失效 */
    private Integer stock;

    /** 商品审核状态，0 待审核 / 1 通过 / 2 驳回 */
    private Integer auditStatus;

    /** 商品上下架状态，1 在售 / 0 下架 */
    private Integer status;

    /** 商品当前单价，用于提示“价格有变化” */
    private BigDecimal price;

    /** 卖家昵称 */
    private String farmerName;

    /** 商品封面图 */
    private String cover;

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

    public String getProductId() {
        return productId;
    }

    public void setProductId(String productId) {
        this.productId = productId;
    }

    public Integer getCount() {
        return count;
    }

    public void setCount(Integer count) {
        this.count = count;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public void setUnitPrice(BigDecimal unitPrice) {
        this.unitPrice = unitPrice;
    }

    public LocalDateTime getAddedAt() {
        return addedAt;
    }

    public void setAddedAt(LocalDateTime addedAt) {
        this.addedAt = addedAt;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public Integer getStock() {
        return stock;
    }

    public void setStock(Integer stock) {
        this.stock = stock;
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

    public BigDecimal getPrice() {
        return price;
    }

    public void setPrice(BigDecimal price) {
        this.price = price;
    }

    public String getFarmerName() {
        return farmerName;
    }

    public void setFarmerName(String farmerName) {
        this.farmerName = farmerName;
    }

    public String getCover() {
        return cover;
    }

    public void setCover(String cover) {
        this.cover = cover;
    }
}
