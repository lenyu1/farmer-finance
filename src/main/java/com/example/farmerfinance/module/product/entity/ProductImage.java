package com.example.farmerfinance.module.product.entity;

import java.time.LocalDateTime;

/**
 * 商品图片表 product_image
 *
 * 一个商品最多 2 张，sort_order 为 0 的是封面。
 * 图片文件存在磁盘，这里只存相对路径。
 */
public class ProductImage {

    /** 图片ID，上传入库时生成 */
    private String id;

    /** 所属商品ID */
    private String productId;

    /** 图片相对路径，如 /upload/product/U.../2026/11/I....jpg */
    private String imageUrl;

    /** 排序号，越小越靠前，0 为封面 */
    private Integer sortOrder;

    /** 上传时间 */
    private LocalDateTime createdAt;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getProductId() {
        return productId;
    }

    public void setProductId(String productId) {
        this.productId = productId;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
