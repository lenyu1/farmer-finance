package com.example.farmerfinance.module.comment.entity;

import java.time.LocalDateTime;

/**
 * 评论实体，对应 comment 表
 *
 * target_type 区分评论对象：PRODUCT 商品 / KNOWLEDGE 知识 / ORDER 订单，
 * 当前只用 PRODUCT，另外两个后续模块可以直接复用这张表。
 */
public class Comment {

    private String id;

    /** 评论人 */
    private String userId;

    /** 评论对象类型：PRODUCT / KNOWLEDGE / ORDER */
    private String targetType;

    /** 评论对象 ID */
    private String targetId;

    /** 评论内容 */
    private String content;

    /** 评分 1~5，可为空表示只留言不打分 */
    private Integer score;

    /** 父评论 ID，为空表示顶层评论 */
    private String parentId;

    /** 1 正常显示 / 0 已隐藏 */
    private Integer status;

    private LocalDateTime createdAt;

    /* ---------------- 列表展示用的关联字段，不落在 comment 表里 ---------------- */

    private String userName;

    private String userRole;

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

    public String getTargetType() {
        return targetType;
    }

    public void setTargetType(String targetType) {
        this.targetType = targetType;
    }

    public String getTargetId() {
        return targetId;
    }

    public void setTargetId(String targetId) {
        this.targetId = targetId;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Integer getScore() {
        return score;
    }

    public void setScore(Integer score) {
        this.score = score;
    }

    public String getParentId() {
        return parentId;
    }

    public void setParentId(String parentId) {
        this.parentId = parentId;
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

    public String getUserName() {
        return userName;
    }

    public void setUserName(String userName) {
        this.userName = userName;
    }

    public String getUserRole() {
        return userRole;
    }

    public void setUserRole(String userRole) {
        this.userRole = userRole;
    }
}
