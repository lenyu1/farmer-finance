package com.example.farmerfinance.module.appoint.entity;

import java.time.LocalDateTime;

/**
 * 预约表 appoint
 *
 * 除了表字段，还带列表/详情要用的关联字段（专家姓名、预约人姓名、身份等），
 * 由 XML 里的别名直接带出，省掉一层 DTO。
 */
public class Appoint {

    /** 预约ID */
    private String id;

    /** 专家ID */
    private String expertId;

    /** 预约人ID */
    private String userId;

    /** 预约时间 */
    private LocalDateTime appointTime;

    /** 提起时间 */
    private LocalDateTime createdAt;

    /** 结束时间 */
    private LocalDateTime endTime;

    /** 预约时长，单位分钟 */
    private Integer duration;

    /** 预约主题 */
    private String topic;

    /** 0待确认 / 1已确认 / 2已完成 / 3已取消 */
    private Integer status;

    /** 备注 */
    private String remark;

    /** 预约人是否已删除：0未删 / 1已删 */
    private Integer deletedByUser;

    /** 专家是否已删除：0未删 / 1已删 */
    private Integer deletedByExpert;

    /** 专家姓名 */
    private String expertName;

    /** 专家地区 */
    private String expertLocation;

    /** 预约人姓名 */
    private String userName;

    /** 预约人身份 */
    private String userRole;

    /** 预约人地区 */
    private String userLocation;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getExpertId() {
        return expertId;
    }

    public void setExpertId(String expertId) {
        this.expertId = expertId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public LocalDateTime getAppointTime() {
        return appointTime;
    }

    public void setAppointTime(LocalDateTime appointTime) {
        this.appointTime = appointTime;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public Integer getDuration() {
        return duration;
    }

    public void setDuration(Integer duration) {
        this.duration = duration;
    }

    public String getTopic() {
        return topic;
    }

    public void setTopic(String topic) {
        this.topic = topic;
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getRemark() {
        return remark;
    }

    public void setRemark(String remark) {
        this.remark = remark;
    }

    public Integer getDeletedByUser() {
        return deletedByUser;
    }

    public void setDeletedByUser(Integer deletedByUser) {
        this.deletedByUser = deletedByUser;
    }

    public Integer getDeletedByExpert() {
        return deletedByExpert;
    }

    public void setDeletedByExpert(Integer deletedByExpert) {
        this.deletedByExpert = deletedByExpert;
    }

    public String getExpertName() {
        return expertName;
    }

    public void setExpertName(String expertName) {
        this.expertName = expertName;
    }

    public String getExpertLocation() {
        return expertLocation;
    }

    public void setExpertLocation(String expertLocation) {
        this.expertLocation = expertLocation;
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

    public String getUserLocation() {
        return userLocation;
    }

    public void setUserLocation(String userLocation) {
        this.userLocation = userLocation;
    }
}
