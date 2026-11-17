package com.example.farmerfinance.module.comment.controller;

import com.example.farmerfinance.common.result.Result;
import com.example.farmerfinance.module.comment.service.CommentService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 评论接口
 *
 * 商品（PRODUCT）当评价用，带评分、一人一条；
 * 知识文章（KNOWLEDGE）当讨论区用，不评分、可发多条，文章作者可清理。
 *
 * 查看不限制登录（页面本身要求登录），发表与删除必须登录。
 */
@RestController
@RequestMapping("/api/comment")
public class CommentController {

    private final CommentService commentService;

    public CommentController(CommentService commentService) {
        this.commentService = commentService;
    }

    /**
     * 评论列表 + 平均分 + 星级分布
     */
    @GetMapping
    public Result<Map<String, Object>> list(
            @RequestParam(value = "targetType", required = false) String targetType,
            @RequestParam(value = "targetId", required = false) String targetId,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(commentService.list(targetType, targetId, page, size, userId));
    }

    /**
     * 发表评论
     * 入参：{ targetType, targetId, content, score }
     * score 只在商品评价（PRODUCT）时使用，知识讨论会被忽略
     */
    @PostMapping
    public Result<Map<String, Object>> add(
            @RequestBody(required = false) Map<String, Object> body,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        Map<String, Object> data = commentService.add(userId, body);
        String type = body == null ? "" : String.valueOf(body.get("targetType")).trim().toUpperCase();
        return Result.ok("KNOWLEDGE".equals(type) ? "评论已发布" : "评价已发布", data);
    }

    /**
     * 删除评论（知识文章的作者可以移除自己文章下的讨论）
     */
    @DeleteMapping("/{id}")
    public Result<Void> remove(
            @PathVariable("id") String id,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(commentService.remove(userId, id), null);
    }
}
