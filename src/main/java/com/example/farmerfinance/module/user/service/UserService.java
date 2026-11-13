package com.example.farmerfinance.module.user.service;

import com.example.farmerfinance.common.exception.BusinessException;
import com.example.farmerfinance.common.util.IdUtil;
import com.example.farmerfinance.module.user.entity.User;
import com.example.farmerfinance.module.user.mapper.UserMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * 用户业务
 */
@Service
public class UserService {

    /** 允许自助注册的身份，ADMIN 不在其中 */
    private static final Set<String> ALLOWED_ROLES = Set.of("FARMER", "INVESTOR", "FUNDER", "EXPERT");

    private final UserMapper userMapper;

    public UserService(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    /**
     * 登录校验，成功返回前端需要的用户信息（不含密码）
     */
    public Map<String, Object> login(String phone, String password) {
        if (phone == null || phone.trim().isEmpty()) {
            throw new BusinessException("请输入手机号");
        }
        if (password == null || password.isEmpty()) {
            throw new BusinessException("请输入密码");
        }

        String loginPhone = phone.trim();
        User user = userMapper.selectByPhone(loginPhone);

        // 账号不存在与密码错误使用同一提示，避免被用来试探手机号是否注册
        if (user == null || !password.equals(user.getPassword())) {
            throw new BusinessException("手机号或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException("该账号已被禁用，请联系平台管理员");
        }

        String name = user.getName();
        if (name == null || name.trim().isEmpty()) {
            name = "用户" + loginPhone.substring(Math.max(0, loginPhone.length() - 4));
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", user.getId());
        data.put("phone", user.getPhone());
        data.put("name", name);
        data.put("role", user.getRole());
        return data;
    }

    /**
     * 注册：只允许农户、投资方、资金方、农业专家四种身份，管理员由平台内部创建
     * 成功返回与登录一致的用户信息，前端可直接进入首页
     */
    public Map<String, Object> register(String phone, String password, String name, String role) {
        String regPhone = phone == null ? "" : phone.trim();
        if (!regPhone.matches("^1\\d{10}$")) {
            throw new BusinessException("请输入 11 位手机号");
        }
        if (password == null || password.length() < 6 || password.length() > 20) {
            throw new BusinessException("密码长度需为 6-20 位");
        }

        String regRole = role == null ? "" : role.trim();
        if (!ALLOWED_ROLES.contains(regRole)) {
            throw new BusinessException("请选择注册身份");
        }

        if (userMapper.selectByPhone(regPhone) != null) {
            throw new BusinessException("该手机号已注册，请直接登录");
        }

        String nick = name == null ? "" : name.trim();
        if (nick.isEmpty()) {
            nick = "用户" + regPhone.substring(7);
        }
        if (nick.length() > 15) {
            throw new BusinessException("昵称不能超过 15 个字");
        }

        User user = new User();
        user.setId(IdUtil.next("U"));
        user.setPhone(regPhone);
        user.setPassword(password);
        user.setName(nick);
        user.setRole(regRole);
        user.setStatus(1);

        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException e) {
            // 并发注册同一手机号时，唯一索引 uk_user_phone 兜底
            throw new BusinessException("该手机号已注册，请直接登录");
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", user.getId());
        data.put("phone", user.getPhone());
        data.put("name", user.getName());
        data.put("role", user.getRole());
        return data;
    }
}
