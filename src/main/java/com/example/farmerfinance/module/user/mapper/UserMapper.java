package com.example.farmerfinance.module.user.mapper;

import com.example.farmerfinance.module.user.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 用户表 user
 */
@Mapper
public interface UserMapper {

    /**
     * 按手机号查询用户（登录、注册查重用）
     */
    User selectByPhone(@Param("phone") String phone);

    /**
     * 按主键查询用户（接口鉴权时校验身份与角色）
     */
    User selectById(@Param("id") String id);

    /**
     * 新增用户（注册）
     */
    int insert(User user);

    /**
     * 后台用户列表：可按身份与关键词（昵称/手机号）筛选，注册时间倒序
     */
    java.util.List<User> selectForAdmin(@Param("role") String role,
                                        @Param("keyword") String keyword,
                                        @Param("limit") int limit);

    /**
     * 启用或禁用账号
     */
    int updateStatus(@Param("id") String id, @Param("status") Integer status);

    /**
     * 按身份统计人数，返回 [{role, cnt}, ...]
     */
    java.util.List<java.util.Map<String, Object>> countByRole();
}
