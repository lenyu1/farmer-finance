package com.example.farmerfinance.module.message.entity;

import java.time.LocalDateTime;

/**
 * 消息表 message
 *
 * 除了表字段，还带了会话列表要用的关联字段（对方昵称、未读数、最后一条消息等），
 * 由 XML 里的别名直接带出，省掉一层 DTO。
 */
public class Message {

    /** 消息ID */
    private String id;

    /** 发送人ID */
    private String senderId;

    /** 接收人ID */
    private String receiverId;

    /** 关联商品ID，作为咨询上下文，可为空 */
    private String productId;

    /** 消息内容 */
    private String content;

    /** 0系统通知 / 1咨询提问 / 2答复回复 / 3平台公告 / 4预约发起通知 / 5预约时间到通知 */
    private Integer type;

    /** 0未读 / 1已读 */
    private Integer status;

    /** 发送时间 */
    private LocalDateTime createdAt;

    /** 阅读时间 */
    private LocalDateTime readAt;

    /** 关联商品名称，LEFT JOIN product 带出 */
    private String productName;

    /** 会话对方ID，会话列表用 */
    private String peerId;

    /** 对方昵称 */
    private String peerName;

    /** 对方身份 FARMER/INVESTOR/... */
    private String peerRole;

    /** 会话里最后一条消息内容 */
    private String lastContent;

    /** 会话最后一条消息时间 */
    private LocalDateTime lastTime;

    /** 该会话里对方发给我的未读数 */
    private Integer unread;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getSenderId() {
        return senderId;
    }

    public void setSenderId(String senderId) {
        this.senderId = senderId;
    }

    public String getReceiverId() {
        return receiverId;
    }

    public void setReceiverId(String receiverId) {
        this.receiverId = receiverId;
    }

    public String getProductId() {
        return productId;
    }

    public void setProductId(String productId) {
        this.productId = productId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Integer getType() {
        return type;
    }

    public void setType(Integer type) {
        this.type = type;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getReadAt() {
        return readAt;
    }

    public void setReadAt(LocalDateTime readAt) {
        this.readAt = readAt;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getPeerId() {
        return peerId;
    }

    public void setPeerId(String peerId) {
        this.peerId = peerId;
    }

    public String getPeerName() {
        return peerName;
    }

    public void setPeerName(String peerName) {
        this.peerName = peerName;
    }

    public String getPeerRole() {
        return peerRole;
    }

    public void setPeerRole(String peerRole) {
        this.peerRole = peerRole;
    }

    public String getLastContent() {
        return lastContent;
    }

    public void setLastContent(String lastContent) {
        this.lastContent = lastContent;
    }

    public LocalDateTime getLastTime() {
        return lastTime;
    }

    public void setLastTime(LocalDateTime lastTime) {
        this.lastTime = lastTime;
    }

    public Integer getUnread() {
        return unread;
    }

    public void setUnread(Integer unread) {
        this.unread = unread;
    }
}
