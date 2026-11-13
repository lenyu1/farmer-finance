package com.example.farmerfinance.module.user.controller;

import com.example.farmerfinance.common.exception.BusinessException;
import com.example.farmerfinance.common.result.Result;
import com.example.farmerfinance.module.user.service.UserService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 用户接口
 */
@RestController
@RequestMapping("/api/user")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    /**
     * 登录
     * 入参：{ "phone": "13800000001", "password": "123456" }
     * 返回：{ "code": 200, "message": "登录成功", "data": { id, phone, name, role } }
     */
    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody Map<String, String> body) {
        String phone = body == null ? null : body.get("phone");
        String password = body == null ? null : body.get("password");
        return Result.ok("登录成功", userService.login(phone, password));
    }

    /**
     * 注册
     * 入参：{ "phone": "13900000001", "password": "123456", "name": "张三", "role": "FARMER" }
     * role 只接受 FARMER / INVESTOR / FUNDER / EXPERT
     * 返回：{ "code": 200, "message": "注册成功", "data": { id, phone, name, role } }
     */
    @PostMapping("/register")
    public Result<Map<String, Object>> register(@RequestBody Map<String, String> body) {
        if (body == null) {
            throw new BusinessException("请求参数不能为空");
        }
        return Result.ok("注册成功", userService.register(
                body.get("phone"),
                body.get("password"),
                body.get("name"),
                body.get("role")
        ));
    }
}
