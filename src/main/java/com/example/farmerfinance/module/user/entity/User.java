package com.example.farmerfinance.module.user.entity;

import java.time.LocalDateTime;

/**
 * 用户表 user
 */
public class User {

    /** 用户ID，注册时由系统生成 */
    private String id;

    /** 手机号，登录账号 */
    private String phone;

    /** 登录密码 */
    private String password;

    /** 用户昵称，默认取手机号后四位 */
    private String name;

    /** 一句话简介，个人主页展示 */
    private String intro;

    /** 所在地区，个人主页展示 */
    private String location;

    /** FARMER农户 / INVESTOR投资方 / FUNDER资金方 / EXPERT农业专家 / ADMIN管理员 */
    private String role;

    /** 1正常 / 0禁用 */
    private Integer status;

    /** 注册时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getIntro() {
        return intro;
    }

    public void setIntro(String intro) {
        this.intro = intro;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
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

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
