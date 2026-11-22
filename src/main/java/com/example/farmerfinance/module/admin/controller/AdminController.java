package com.example.farmerfinance.module.admin.controller;

import com.example.farmerfinance.common.result.Result;
import com.example.farmerfinance.module.admin.service.AdminService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 管理后台接口
 *
 * 商品审核 + 用户管理，调用者必须是 ADMIN，身份由 X-User-Id 头查库校验。
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    /**
     * 顶部统计：待审/已通过/已驳回商品数、用户总数、各身份人数
     */
    @GetMapping("/stats")
    public Result<Map<String, Object>> stats(
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(adminService.stats(userId));
    }

    /**
     * 商品列表，auditStatus 为空查全部
     */
    @GetMapping("/products")
    public Result<List<Map<String, Object>>> products(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestParam(value = "auditStatus", required = false) String auditStatus,
            @RequestParam(value = "keyword", required = false) String keyword) {
        return Result.ok(adminService.listProducts(userId, auditStatus, keyword));
    }

    /**
     * 商品详情，审核时看图和完整描述
     */
    @GetMapping("/products/{id}")
    public Result<Map<String, Object>> productDetail(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @PathVariable("id") String id) {
        return Result.ok(adminService.productDetail(userId, id));
    }

    /**
     * 审核商品：{ auditStatus: 1通过 / 2驳回, remark: 驳回原因 }
     */
    @PutMapping("/products/{id}/audit")
    public Result<Map<String, Object>> audit(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @PathVariable("id") String id,
            @RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> data = adminService.auditProduct(userId, id, body);
        String message = "已驳回，农户可修改后重新提交";
        if (Integer.valueOf(1).equals(data.get("auditStatus"))) {
            message = "审核通过，商品已上架到货源大厅";
        }
        return Result.ok(message, data);
    }

    /**
     * 上下架：{ status: 1上架 / 0下架 }
     */
    @PutMapping("/products/{id}/status")
    public Result<Map<String, Object>> productStatus(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @PathVariable("id") String id,
            @RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> data = adminService.updateProductStatus(userId, id, body);
        String message = Integer.valueOf(1).equals(data.get("status")) ? "商品已上架" : "商品已下架";
        return Result.ok(message, data);
    }

    /**
     * 用户列表，带各身份人数
     */
    @GetMapping("/users")
    public Result<Map<String, Object>> users(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestParam(value = "role", required = false) String role,
            @RequestParam(value = "keyword", required = false) String keyword) {
        return Result.ok(adminService.listUsers(userId, role, keyword));
    }

    /**
     * 启用/禁用账号：{ status: 1启用 / 0禁用 }
     */
    @PutMapping("/users/{id}/status")
    public Result<Map<String, Object>> userStatus(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @PathVariable("id") String id,
            @RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> data = adminService.updateUserStatus(userId, id, body);
        String message = Integer.valueOf(1).equals(data.get("status")) ? "账号已启用" : "账号已禁用";
        return Result.ok(message, data);
    }

    /**
     * 需求审核列表，auditStatus 为空查全部
     */
    @GetMapping("/demands")
    public Result<List<Map<String, Object>>> demands(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestParam(value = "auditStatus", required = false) String auditStatus,
            @RequestParam(value = "keyword", required = false) String keyword) {
        return Result.ok(adminService.listDemands(userId, auditStatus, keyword));
    }

    /**
     * 审核需求：{ auditStatus: 1通过 / 2驳回, remark: 驳回原因 }
     */
    @PutMapping("/demands/{id}/audit")
    public Result<Map<String, Object>> auditDemand(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @PathVariable("id") String id,
            @RequestBody(required = false) Map<String, Object> body) {
        Map<String, Object> data = adminService.auditDemand(userId, id, body);
        String message = Integer.valueOf(1).equals(data.get("auditStatus")) ? "审核通过，需求已发布到需求大厅" : "已驳回";
        return Result.ok(message, data);
    }
}
