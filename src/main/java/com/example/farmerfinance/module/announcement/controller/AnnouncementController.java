package com.example.farmerfinance.module.announcement.controller;

import com.example.farmerfinance.common.result.Result;
import com.example.farmerfinance.module.announcement.service.AnnouncementService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 平台公告接口
 *
 * - GET  /api/announcement          公开列表（仅显示中的公告，所有角色可看）
 * - GET  /api/announcement/admin    管理端全量列表（仅管理员）
 * - POST /api/announcement          新建公告（仅管理员）
 * - PUT  /api/announcement/{id}     编辑公告（仅管理员）
 * - DELETE /api/announcement/{id}   删除公告（仅管理员）
 */
@RestController
@RequestMapping("/api/announcement")
public class AnnouncementController {

    private final AnnouncementService announcementService;

    public AnnouncementController(AnnouncementService announcementService) {
        this.announcementService = announcementService;
    }

    /** 公开列表，只返回显示中的公告 */
    @GetMapping
    public Result<List<Map<String, Object>>> list() {
        return Result.ok(announcementService.list());
    }

    /** 管理端全量列表 */
    @GetMapping("/admin")
    public Result<List<Map<String, Object>>> listAll(
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(announcementService.listAll(userId));
    }

    /** 新建公告 */
    @PostMapping
    public Result<Map<String, Object>> create(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @RequestBody(required = false) Map<String, Object> body) {
        return Result.ok("已发布", announcementService.create(userId, body));
    }

    /** 编辑公告 */
    @PutMapping("/{id}")
    public Result<Map<String, Object>> update(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @PathVariable("id") String id,
            @RequestBody(required = false) Map<String, Object> body) {
        return Result.ok("已保存", announcementService.update(userId, id, body));
    }

    /** 删除公告 */
    @DeleteMapping("/{id}")
    public Result<Object> remove(
            @RequestHeader(value = "X-User-Id", required = false) String userId,
            @PathVariable("id") String id) {
        announcementService.remove(userId, id);
        return Result.ok("已删除", null);
    }
}
