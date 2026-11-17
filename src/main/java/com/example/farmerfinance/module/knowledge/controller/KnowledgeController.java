package com.example.farmerfinance.module.knowledge.controller;

import com.example.farmerfinance.common.result.Result;
import com.example.farmerfinance.module.knowledge.service.KnowledgeService;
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
 * 农业知识接口
 *
 * 阅读对所有登录用户开放；发布、修改、删除只能由农业专家操作。
 */
@RestController
@RequestMapping("/api/knowledge")
public class KnowledgeController {

    private final KnowledgeService knowledgeService;

    public KnowledgeController(KnowledgeService knowledgeService) {
        this.knowledgeService = knowledgeService;
    }

    /**
     * 文章列表，只返回已发布
     *
     * @param category 分类，空表示全部
     * @param keyword  标题或正文关键词
     */
    @GetMapping
    public Result<Map<String, Object>> list(
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size) {
        return Result.ok(knowledgeService.list(category, keyword, page, size));
    }

    /**
     * 四个分类及各自篇数
     */
    @GetMapping("/categories")
    public Result<Map<String, Object>> categories() {
        return Result.ok(knowledgeService.categories());
    }

    /**
     * 热门文章
     */
    @GetMapping("/hot")
    public Result<Map<String, Object>> hot(
            @RequestParam(value = "limit", required = false) Integer limit) {
        return Result.ok(knowledgeService.hot(limit));
    }

    /**
     * 专家榜：按文章总浏览量排序
     */
    @GetMapping("/experts")
    public Result<Map<String, Object>> experts(
            @RequestParam(value = "limit", required = false) Integer limit) {
        return Result.ok(knowledgeService.experts(limit));
    }

    /**
     * 我的文章，含草稿，仅专家可用
     */
    @GetMapping("/mine")
    public Result<Map<String, Object>> mine(
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(knowledgeService.mine(userId, page, size));
    }

    /**
     * 文章详情，阅读量在这里 +1
     */
    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(
            @PathVariable("id") String id,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(knowledgeService.detail(id, userId));
    }

    /**
     * 发布文章
     * 入参：{ title, category, content, status }，status 0 存草稿 / 1 发布
     */
    @PostMapping
    public Result<Map<String, Object>> create(
            @RequestBody(required = false) Map<String, Object> body,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok("文章已保存", knowledgeService.create(userId, body));
    }

    @PutMapping("/{id}")
    public Result<Map<String, Object>> update(
            @PathVariable("id") String id,
            @RequestBody(required = false) Map<String, Object> body,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok("文章已更新", knowledgeService.update(userId, id, body));
    }

    @DeleteMapping("/{id}")
    public Result<Void> remove(
            @PathVariable("id") String id,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        knowledgeService.remove(userId, id);
        return Result.ok("文章已删除", null);
    }
}
