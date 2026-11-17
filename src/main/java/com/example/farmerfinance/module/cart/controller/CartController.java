package com.example.farmerfinance.module.cart.controller;

import com.example.farmerfinance.common.result.Result;
import com.example.farmerfinance.module.cart.service.CartService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 购物车接口
 *
 * 所有角色都能采购，所以这里只校验登录与账号状态，不限制角色。
 */
@RestController
@RequestMapping("/api/cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    /**
     * 加入购物车
     * 入参：{ productId, count }，同一商品重复加入会把数量累加
     */
    @PostMapping
    public Result<Map<String, Object>> add(
            @RequestBody(required = false) Map<String, Object> body,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok("已加入购物车", cartService.add(userId, body));
    }

    /**
     * 购物车列表 + 合计，首页角标也复用这个接口的 totalCount / totalAmount
     */
    @GetMapping
    public Result<Map<String, Object>> list(
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(cartService.list(userId));
    }

    /**
     * 修改采购数量
     * 入参：{ count }
     */
    @PutMapping("/{id}")
    public Result<Map<String, Object>> updateCount(
            @PathVariable("id") String id,
            @RequestBody(required = false) Map<String, Object> body,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok("已更新数量", cartService.updateCount(userId, id, body));
    }

    /**
     * 删除购物车中的一行
     */
    @DeleteMapping("/{id}")
    public Result<Void> remove(
            @PathVariable("id") String id,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        cartService.remove(userId, id);
        return Result.ok("已移出购物车", null);
    }

    /**
     * 清空购物车
     */
    @DeleteMapping
    public Result<Map<String, Object>> clear(
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        int removed = cartService.clear(userId);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("removed", removed);
        return Result.ok(removed > 0 ? "已清空购物车" : "购物车本来就是空的", data);
    }
}
