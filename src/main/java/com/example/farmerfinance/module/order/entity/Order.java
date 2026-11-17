package com.example.farmerfinance.module.order.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单表 order（order 是 MySQL 保留字，XML 里要加反引号）
 *
 * 设计上「一个订单只含一件商品」，商品名称、单位、单价都在下单时存成快照，
 * 所以不需要订单明细表；购物车多件一起结算时按商品拆成多笔订单。
 */
public class Order {

    /** 订单ID */
    private String id;

    /** 卖家ID */
    private String sellerId;

    /** 买家ID */
    private String buyerId;

    /** 商品ID */
    private String productId;

    /** 下单时的商品名快照 */
    private String productName;

    /** 数量，单位同 unit */
    private Integer count;

    /** 下单时的单位快照 */
    private String unit;

    /** 成交单价快照 */
    private BigDecimal unitPrice;

    /** 订单总金额 = 单价 × 数量 */
    private BigDecimal totalAmount;

    /** 收货地址 */
    private String address;

    /** 收货人 */
    private String receiverName;

    /** 收货电话 */
    private String receiverPhone;

    /** 0待付款/1待发货/2已发货/3已完成/4已取消 */
    private Integer orderStatus;

    /** 0未支付/1已支付/2已退款 */
    private Integer payStatus;

    /** 发货时间 */
    private LocalDateTime shippedAt;

    /** 订单备注 */
    private String remark;

    /** 下单时间 */
    private LocalDateTime createdAt;

    /** 完成时间（取消的订单也写，作为收尾时间） */
    private LocalDateTime finishedAt;

    /** 卖家昵称，列表带出 */
    private String sellerName;

    /** 买家昵称，列表带出 */
    private String buyerName;

    /** 商品封面，列表带出 */
    private String productCover;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getSellerId() {
        return sellerId;
    }

    public void setSellerId(String sellerId) {
        this.sellerId = sellerId;
    }

    public String getBuyerId() {
        return buyerId;
    }

    public void setBuyerId(String buyerId) {
        this.buyerId = buyerId;
    }

    public String getProductId() {
        return productId;
    }

    public void setProductId(String productId) {
        this.productId = productId;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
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

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getReceiverName() {
        return receiverName;
    }

    public void setReceiverName(String receiverName) {
        this.receiverName = receiverName;
    }

    public String getReceiverPhone() {
        return receiverPhone;
    }

    public void setReceiverPhone(String receiverPhone) {
        this.receiverPhone = receiverPhone;
    }

    public Integer getOrderStatus() {
        return orderStatus;
    }

    public void setOrderStatus(Integer orderStatus) {
        this.orderStatus = orderStatus;
    }

    public Integer getPayStatus() {
        return payStatus;
    }

    public void setPayStatus(Integer payStatus) {
        this.payStatus = payStatus;
    }

    public LocalDateTime getShippedAt() {
        return shippedAt;
    }

    public void setShippedAt(LocalDateTime shippedAt) {
        this.shippedAt = shippedAt;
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

    public LocalDateTime getFinishedAt() {
        return finishedAt;
    }

    public void setFinishedAt(LocalDateTime finishedAt) {
        this.finishedAt = finishedAt;
    }

    public String getSellerName() {
        return sellerName;
    }

    public void setSellerName(String sellerName) {
        this.sellerName = sellerName;
    }

    public String getBuyerName() {
        return buyerName;
    }

    public void setBuyerName(String buyerName) {
        this.buyerName = buyerName;
    }

    public String getProductCover() {
        return productCover;
    }

    public void setProductCover(String productCover) {
        this.productCover = productCover;
    }
}
