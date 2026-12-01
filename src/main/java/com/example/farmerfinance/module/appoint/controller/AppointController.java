package com.example.farmerfinance.module.appoint.controller;

import com.example.farmerfinance.common.result.Result;
import com.example.farmerfinance.module.appoint.service.AppointService;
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
 * 预约接口
 *
 * 谁都可以预约专家（任意登录角色），所以提交预约只校验登录与账号状态，不限制身份。
 * 鉴权统一走 X-User-Id 请求头，和知识、消息模块一致。
 */
@RestController
@RequestMapping("/api/appoint")
public class AppointController {

    private final AppointService appointService;

    public AppointController(AppointService appointService) {
        this.appointService = appointService;
    }

    /**
     * 专家列表：领域筛选 + 关键词搜索 + 排序 + 分页
     *
     * @param category 领域，空/「全部」表示不限
     * @param keyword  姓名/地区/领域关键词
     * @param sort     hot 综合热度（默认）/ appoint 预约最多 / view 阅读最高
     */
    @GetMapping("/experts")
    public Result<Map<String, Object>> experts(
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "sort", required = false) String sort,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return Result.ok(appointService.experts(category, keyword, sort, page, size));
    }

    /**
     * 排行榜 Top N
     */
    @GetMapping("/rank")
    public Result<Map<String, Object>> rank(
            @RequestParam(value = "limit", required = false) Integer limit) {
        return Result.ok(appointService.rank(limit));
    }

    /**
     * 我发起的预约
     */
    @GetMapping("/my")
    public Result<Map<String, Object>> my(
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(appointService.my(userId));
    }

    /**
     * 我收到的预约（仅专家）
     */
    @GetMapping("/received")
    public Result<Map<String, Object>> received(
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(appointService.received(userId));
    }

    /**
     * 提交预约
     * 入参：{ expertId, appointTime, duration, topic, remark }
     */
    @PostMapping
    public Result<Map<String, Object>> create(
            @RequestBody(required = false) Map<String, Object> body,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok("预约已提交", appointService.create(userId, body));
    }

    /**
     * 处理预约：专家确认/完成/拒绝，预约人取消
     * 入参：{ status }，1确认 / 2完成 / 3取消
     */
    @PutMapping("/{id}/status")
    public Result<Map<String, Object>> updateStatus(
            @PathVariable("id") String id,
            @RequestBody(required = false) Map<String, Object> body,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok("操作成功", appointService.updateStatus(userId, id, body));
    }

    /**
     * 删除预约记录（预约人或专家本人）
     */
    @DeleteMapping("/{id}")
    public Result<Map<String, Object>> delete(
            @PathVariable("id") String id,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok("已删除预约", appointService.delete(userId, id));
    }
}
