package com.example.farmerfinance.common.constant;

import java.util.List;
import java.util.Set;

/**
 * 平台五种身份
 *
 * 与数据库 user.role 的 ENUM('FARMER','INVESTOR','FUNDER','EXPERT','ADMIN') 一一对应。
 * 判断身份时统一用这里的常量，不要在各处散落字符串，避免再写出「PARTNER 合作方」
 * 这种实际并不存在的角色。
 */
public final class UserRole {

    /** 农户：发布货源、申请融资、采购下单 */
    public static final String FARMER = "FARMER";

    /** 投资方：发布采购需求、下单采购 */
    public static final String INVESTOR = "INVESTOR";

    /** 资金方：审核融资申请、放款 */
    public static final String FUNDER = "FUNDER";

    /** 农业专家：发布知识文章、答疑 */
    public static final String EXPERT = "EXPERT";

    /** 平台管理员：审核货源、管理用户，由平台内部创建 */
    public static final String ADMIN = "ADMIN";

    /** 全部五种身份，顺序与数据库 ENUM 一致 */
    public static final List<String> ALL = List.of(FARMER, INVESTOR, FUNDER, EXPERT, ADMIN);

    /** 允许自助注册的身份：管理员不开放注册 */
    public static final Set<String> REGISTERABLE = Set.of(FARMER, INVESTOR, FUNDER, EXPERT);

    private UserRole() {
    }

    /** 是否是平台承认的五个身份之一 */
    public static boolean isValid(String role) {
        return role != null && ALL.contains(role.trim());
    }

    /** 是否允许用户自己注册这个身份 */
    public static boolean canRegister(String role) {
        return role != null && REGISTERABLE.contains(role.trim());
    }
}
