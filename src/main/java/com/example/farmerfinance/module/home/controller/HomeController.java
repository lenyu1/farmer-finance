package com.example.farmerfinance.module.home.controller;

import com.example.farmerfinance.common.result.Result;
import com.example.farmerfinance.module.home.service.HomeService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 首页接口
 *
 * 目前只有待办：按当前登录角色返回实时聚合出的待办条目，
 * 前端主页显示前三条，点「全部」弹窗展示完整列表。
 */
@RestController
@RequestMapping("/api/home")
public class HomeController {

    private final HomeService homeService;

    public HomeController(HomeService homeService) {
        this.homeService = homeService;
    }

    /**
     * 我的待办，只返回数量大于 0 的条目
     */
    @GetMapping("/todos")
    public Result<Object> todos(
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(homeService.todos(userId));
    }
}
