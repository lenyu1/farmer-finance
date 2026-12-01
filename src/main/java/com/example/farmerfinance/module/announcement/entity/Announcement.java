package com.example.farmerfinance.module.announcement.entity;

import java.time.LocalDateTime;

/**
 * 平台公告表 announcement
 *
 * 由管理员在「管理后台」发布，普通用户在「公告」页与主页「平台公告」模块查看。
 * publisherName 由 XML 里的 LEFT JOIN user 直接带出，省掉一层 DTO。
 */
public class Announcement {

    /** 公告ID */
    private String id;

    /** 公告标题 */
    private String title;

    /** 公告内容 */
    private String content;

    /** 是否置顶：0否 / 1是 */
    private Integer isTop;

    /** 状态：0隐藏 / 1显示 */
    private Integer status;

    /** 发布人（管理员）ID */
    private String publisherId;

    /** 发布人昵称，LEFT JOIN user 带出 */
    private String publisherName;

    /** 发布时间 */
    private LocalDateTime createdAt;

    /** 最近更新时间 */
    private LocalDateTime updatedAt;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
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

    public Integer getIsTop() {
        return isTop;
    }

    public void setIsTop(Integer isTop) {
        this.isTop = isTop;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getPublisherId() {
        return publisherId;
    }

    public void setPublisherId(String publisherId) {
        this.publisherId = publisherId;
    }

    public String getPublisherName() {
        return publisherName;
    }

    public void setPublisherName(String publisherName) {
        this.publisherName = publisherName;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
