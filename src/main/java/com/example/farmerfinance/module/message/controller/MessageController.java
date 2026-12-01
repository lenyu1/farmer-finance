package com.example.farmerfinance.module.message.controller;

import com.example.farmerfinance.common.result.Result;
import com.example.farmerfinance.module.message.service.MessageService;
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
 * 站内消息接口
 *
 * 所有角色都能聊天，所以这里只校验登录与账号状态，不限制身份。
 * 鉴权统一走 X-User-Id 请求头，和购物车一致。
 */
@RestController
@RequestMapping("/api/message")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    /**
     * 会话列表：每个对话对象的最后一条消息 + 未读数，按时间倒序
     */
    @GetMapping("/conversations")
    public Result<Map<String, Object>> conversations(
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(messageService.conversations(userId));
    }

    /**
     * 某个会话的消息，分页，按时间正序返回；打开即标记已读
     *
     * @param peerId 对话对象用户ID
     */
    @GetMapping("/thread")
    public Result<Map<String, Object>> thread(
            @RequestParam(value = "peerId", required = false) String peerId,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(messageService.thread(userId, peerId, page, size));
    }

    /**
     * 发消息
     * 入参：{ toUserId, content, productId }，productId 只是咨询上下文，可为空
     */
    @PostMapping
    public Result<Map<String, Object>> send(
            @RequestBody(required = false) Map<String, Object> body,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok("已发送", messageService.send(userId, body));
    }

    /**
     * 把某个会话标记为已读
     * 入参：{ peerId }
     */
    @PutMapping("/read")
    public Result<Map<String, Object>> markRead(
            @RequestBody(required = false) Map<String, Object> body,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(messageService.markRead(userId, body));
    }

    /**
     * 删除会话（单边软删除，只隐藏自己这边的记录）
     *
     * @param peerId 对话对象用户ID
     */
    @DeleteMapping("/thread")
    public Result<Map<String, Object>> deleteThread(
            @RequestParam(value = "peerId", required = false) String peerId,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok("已删除会话", messageService.deleteThread(userId, peerId));
    }

    /**
     * 删除单条消息（单边软删除，只隐藏自己这边）
     *
     * @param id 消息ID
     */
    @DeleteMapping("/{id}")
    public Result<Map<String, Object>> deleteMessage(
            @PathVariable("id") String id,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok("已删除消息", messageService.deleteMessage(userId, id));
    }

    /**
     * 新消息提醒：返回游标之后别人发给我的新消息，前端据此弹提示
     *
     * 第一次不带游标时只定基线、返回空列表；未登录静默返回空。
     *
     * @param cursorTime 上一轮的游标时间（ISO）
     * @param cursorId   上一轮的游标消息ID
     */
    @GetMapping("/notice")
    public Result<Map<String, Object>> notice(
            @RequestParam(value = "cursorTime", required = false) String cursorTime,
            @RequestParam(value = "cursorId", required = false) String cursorId,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(messageService.notice(userId, cursorTime, cursorId));
    }

    /**
     * 未读总数，导航栏角标用，未登录返回 0 而不是报错
     */
    @GetMapping("/unread")
    public Result<Map<String, Object>> unread(
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(messageService.unread(userId));
    }
}
