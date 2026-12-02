package com.example.farmerfinance.module.demand.controller;

import com.example.farmerfinance.common.result.Result;
import com.example.farmerfinance.module.demand.service.DemandService;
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

import java.util.Map;

/**
 * 需求接口
 *
 * 所有角色都能浏览需求大厅；只有投资方可以发布需求；
 * 关闭 / 删除只对发布人本人开放。
 */
@RestController
@RequestMapping("/api/demand")
public class DemandController {

    private final DemandService demandService;

    public DemandController(DemandService demandService) {
        this.demandService = demandService;
    }

    /**
     * 发布需求
     * 入参：{ title, category, quantity, expectPrice?, deadline?, content }
     */
    @PostMapping
    public Result<Map<String, Object>> publish(
            @RequestBody(required = false) Map<String, Object> body,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok("需求已发布", demandService.publish(userId, body));
    }

    /**
     * 需求大厅：category / status / keyword 可选
     */
    @GetMapping
    public Result<Object> list(
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "status", required = false) Integer status,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(demandService.listHall(userId, category, status, keyword));
    }

    /**
     * 我发布的需求
     */
    @GetMapping("/my")
    public Result<Object> my(
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(demandService.listMine(userId));
    }

    /**
     * 需求详情：只返回这一条
     */
    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(
            @PathVariable("id") String id,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(demandService.detail(userId, id));
    }

    /**
     * 编辑需求：发布人本人修改后重新提交，重新进入审核队列
     */
    @PutMapping("/{id}")
    public Result<Map<String, Object>> update(
            @PathVariable("id") String id,
            @RequestBody(required = false) Map<String, Object> body,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok("需求已重新提交审核", demandService.update(userId, id, body));
    }

    /**
     * 关闭需求
     */
    @PutMapping("/{id}/close")
    public Result<Void> close(
            @PathVariable("id") String id,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        demandService.close(userId, id);
        return Result.ok("已关闭需求", null);
    }

    /**
     * 重新打开需求（已关闭 -> 待响应）
     */
    @PutMapping("/{id}/reopen")
    public Result<Void> reopen(
            @PathVariable("id") String id,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        demandService.reopen(userId, id);
        return Result.ok("已重新打开需求", null);
    }

    /**
     * 标记已匹配（待响应 -> 已匹配）
     */
    @PutMapping("/{id}/match")
    public Result<Void> match(
            @PathVariable("id") String id,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        demandService.match(userId, id);
        return Result.ok("已标记为匹配", null);
    }

    /**
     * 取消匹配（已匹配 -> 待响应）
     */
    @PutMapping("/{id}/unmatch")
    public Result<Void> unmatch(
            @PathVariable("id") String id,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        demandService.unmatch(userId, id);
        return Result.ok("已取消匹配", null);
    }

    /**
     * 删除需求
     */
    @DeleteMapping("/{id}")
    public Result<Void> remove(
            @PathVariable("id") String id,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        demandService.remove(userId, id);
        return Result.ok("已删除需求", null);
    }
}
