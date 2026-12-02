package com.example.farmerfinance.module.user.controller;

import com.example.farmerfinance.common.exception.BusinessException;
import com.example.farmerfinance.common.result.Result;
import com.example.farmerfinance.module.user.service.UserService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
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

    /**
     * 自己的个人主页（含完整手机号）
     */
    @GetMapping("/profile")
    public Result<Map<String, Object>> myProfile(
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(userService.profile(userId, userId));
    }

    /**
     * 查看某个人的个人主页
     * 管理员主页只对本人开放，其他人访问返回 code=403「该用户未开放个人主页」
     */
    @GetMapping("/{id}/profile")
    public Result<Map<String, Object>> profile(
            @PathVariable("id") String id,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(userService.profile(userId, id));
    }

    /**
     * 修改个人资料
     * 入参：{ "name": "张三", "intro": "一句话简介", "location": "浙江杭州" }
     */
    @PutMapping("/profile")
    public Result<Map<String, Object>> updateProfile(
            @RequestBody(required = false) Map<String, Object> body,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok("资料已更新", userService.updateProfile(userId, body));
    }

    /**
     * 在别人主页写一条评价
     * 只有农户能评价投资方 / 资金方 / 专家，每人每天对同一个人最多 2 条
     * 入参：{ "content": "放款很快", "score": 5 }
     */
    @PostMapping("/{id}/comment")
    public Result<Map<String, Object>> writeComment(
            @PathVariable("id") String id,
            @RequestBody(required = false) Map<String, Object> body,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok("评价已发布", userService.writeComment(userId, id, body));
    }

    /**
     * 管理员删除主页评价（软删除，保留删除人与时间）
     */
    @DeleteMapping("/comment/{id}")
    public Result<Object> deleteComment(
            @PathVariable("id") String id,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        userService.deleteComment(userId, id);
        return Result.ok("评价已删除", null);
    }
}
