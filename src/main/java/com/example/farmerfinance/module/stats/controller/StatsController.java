package com.example.farmerfinance.module.stats.controller;

import com.example.farmerfinance.common.result.Result;
import com.example.farmerfinance.module.stats.service.StatsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 数据看板接口
 *
 * 统一入口 GET /api/stats/dashboard，服务端按 X-User-Id 查库确定角色，
 * 返回该角色对应的经营/运营指标，前端 ECharts 大屏直接渲染。
 */
@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    /**
     * 数据看板总数据
     *
     * @param days 趋势统计天数（1~90，默认 30）
     * @param type 视角：sale 销售/卖出、purchase 进货/买入、
     *             system 管理员的系统数据（实时平台快照，不受 days 过滤）
     * @param role 系统数据的身份下钻，仅管理员 + system 生效
     */
    @GetMapping("/dashboard")
    public Result<Map<String, Object>> dashboard(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestParam(value = "days", required = false) Integer days,
            @RequestParam(value = "type", required = false) String type,
            @RequestParam(value = "role", required = false) String role) {
        return Result.ok(statsService.dashboard(userId, days, type, role));
    }
}
