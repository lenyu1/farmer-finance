package com.example.farmerfinance.module.product.controller;

import com.example.farmerfinance.common.result.Result;
import com.example.farmerfinance.module.product.service.ProductService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 商品接口（农户货源管理）
 *
 * 鉴权沿用项目现有的简单方案：前端把登录用户的 id 放在 X-User-Id 头里，
 * 后端据此查库校验角色，不使用 JWT。
 */
@RestController
@RequestMapping("/api/product")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    /**
     * 发布货源
     * 入参：{ name, category, price, unit, stock, detail, images: ["/upload/...jpg", ...] }
     * 返回：{ code:200, message:"已提交，等待平台审核", data:{ id, name, statusText, listedAt } }
     */
    @PostMapping
    public Result<Map<String, Object>> publish(
            @RequestBody(required = false) Map<String, Object> body,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok("已提交，等待平台审核", productService.publish(userId, body));
    }

    /**
     * 我的货源
     * 返回：当前农户发布的商品列表，按上架时间倒序，含封面图路径
     */
    @GetMapping("/my")
    public Result<List<Map<String, Object>>> listMine(
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(productService.listMine(userId));
    }

    /**
     * 货源大厅列表
     * 参数：category（品类，可空）、keyword（商品名/农户名，可空）、sort（latest/priceAsc/priceDesc）
     * 只返回审核通过、在售且有库存的商品，按上架时间倒序
     */
    @GetMapping
    public Result<List<Map<String, Object>>> listHall(
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "sort", required = false) String sort) {
        return Result.ok(productService.listHall(category, keyword, sort));
    }

    /**
     * 商品详情
     * 返回商品信息、全部图片和农户昵称；未审核通过的商品只有发布者和管理员能看
     */
    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(
            @PathVariable("id") String id,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(productService.detail(userId, id));
    }

    /**
     * 编辑商品
     * 入参同发布；改动后重新进入审核队列，图片整体替换
     */
    @PutMapping("/{id}")
    public Result<Map<String, Object>> update(
            @PathVariable("id") String id,
            @RequestBody(required = false) Map<String, Object> body,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok("修改已提交，等待平台重新审核", productService.update(userId, id, body));
    }

    /**
     * 上架 / 下架
     * 入参：{ status: 1 上架 / 0 下架 }，只有审核通过的商品能上架
     */
    @PutMapping("/{id}/status")
    public Result<Map<String, Object>> updateStatus(
            @PathVariable("id") String id,
            @RequestBody(required = false) Map<String, Object> body,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        Map<String, Object> data = productService.setStatus(userId, id, body);
        String message = Integer.valueOf(1).equals(data.get("status")) ? "已上架" : "已下架";
        return Result.ok(message, data);
    }

    /**
     * 删除商品
     * 数据库记录（含 product_image）与磁盘图片文件一起删除
     */
    @DeleteMapping("/{id}")
    public Result<Map<String, Object>> delete(
            @PathVariable("id") String id,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        int removed = productService.delete(userId, id);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("removedImages", removed);
        String message = removed > 0
                ? "已删除商品，同时清理 " + removed + " 张图片"
                : "已删除商品";
        return Result.ok(message, data);
    }
}
