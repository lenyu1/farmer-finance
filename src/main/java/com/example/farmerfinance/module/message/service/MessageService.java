package com.example.farmerfinance.module.message.service;

import com.example.farmerfinance.common.exception.BusinessException;
import com.example.farmerfinance.common.util.IdUtil;
import com.example.farmerfinance.module.appoint.mapper.AppointMapper;
import com.example.farmerfinance.module.appoint.service.AppointService;
import com.example.farmerfinance.module.message.entity.Message;
import com.example.farmerfinance.module.message.mapper.MessageMapper;
import com.example.farmerfinance.module.product.entity.Product;
import com.example.farmerfinance.module.product.mapper.ProductMapper;
import com.example.farmerfinance.module.user.entity.User;
import com.example.farmerfinance.module.user.mapper.UserMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 站内消息业务
 *
 * 设计要点：
 * 1. 会话是「两个用户」之间的一条线，不按商品拆。同一买家问同一农户的十件货，
 *    仍然只有一条会话，商品只作为本次咨询的上下文挂在消息上。
 * 2. 未读只统计「别人发给我、我还没看」的消息，打开会话即整条会话标记已读。
 * 3. 不能给自己发消息；对方被禁用时只保留历史，不允许继续发送。
 */
@Service
public class MessageService {

    /** 单条消息长度上限，与 message.content 的 varchar(500) 对齐 */
    private static final int MAX_LENGTH = 500;

    /** 一次提醒最多带回几条新消息，多了也没人看得过来 */
    private static final int NOTICE_LIMIT = 5;

    private static final DateTimeFormatter HM = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter MD = DateTimeFormatter.ofPattern("MM-dd");
    private static final DateTimeFormatter FULL = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private final MessageMapper messageMapper;
    private final UserMapper userMapper;
    private final ProductMapper productMapper;
    private final AppointMapper appointMapper;
    private final AppointService appointService;

    public MessageService(MessageMapper messageMapper,
                          UserMapper userMapper,
                          ProductMapper productMapper,
                          AppointMapper appointMapper,
                          AppointService appointService) {
        this.messageMapper = messageMapper;
        this.userMapper = userMapper;
        this.productMapper = productMapper;
        this.appointMapper = appointMapper;
        this.appointService = appointService;
    }

    /**
     * 会话列表：按最后一条消息时间倒序，带未读数
     */
    public Map<String, Object> conversations(String userId) {
        User me = requireUser(userId);
        List<Message> rows = messageMapper.selectConversations(me.getId());

        List<Map<String, Object>> items = new ArrayList<>(rows.size());
        int totalUnread = 0;

        for (Message m : rows) {
            int unread = m.getUnread() == null ? 0 : m.getUnread();
            totalUnread += unread;

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("peerId", m.getPeerId());
            item.put("peerName", nameOr(m.getPeerName()));
            item.put("peerRole", m.getPeerRole());
            item.put("peerRoleText", roleText(m.getPeerRole()));
            item.put("lastContent", m.getLastContent() == null ? "" : m.getLastContent());
            item.put("lastTime", timeText(m.getLastTime()));
            item.put("unread", unread);
            item.put("productId", m.getProductId());
            item.put("productName", m.getProductName());
            items.add(item);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("items", items);
        data.put("count", items.size());
        data.put("totalUnread", totalUnread);
        return data;
    }

    /**
     * 某个会话的消息，按时间正序返回（老的在上，新的在下）
     * 打开即把对方发给我的消息标记为已读
     */
    public Map<String, Object> thread(String userId, String peerId, Integer page, Integer size) {
        User me = requireUser(userId);
        String target = text(peerId);
        if (target.isEmpty()) {
            throw new BusinessException("请选择聊天对象");
        }
        if (target.equals(me.getId())) {
            throw new BusinessException("不能和自己聊天");
        }

        User peer = userMapper.selectById(target);
        if (peer == null) {
            throw new BusinessException("对方账号不存在或已注销");
        }

        int p = page == null || page < 1 ? 1 : page;
        int s = size == null || size < 1 ? 30 : Math.min(size, 50);
        int offset = (p - 1) * s;

        List<Message> rows = messageMapper.selectThread(me.getId(), peer.getId(), offset, s);
        Collections.reverse(rows);

        List<Map<String, Object>> messages = new ArrayList<>(rows.size());
        for (Message m : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", m.getId());
            item.put("fromMe", me.getId().equals(m.getSenderId()));
            item.put("content", m.getContent());
            item.put("timeText", timeText(m.getCreatedAt()));
            item.put("dateText", dateText(m.getCreatedAt()));
            item.put("productId", m.getProductId());
            item.put("productName", m.getProductName());
            messages.add(item);
        }

        int total = messageMapper.countThread(me.getId(), peer.getId());
        // 打开会话即已读，返回 updated 让前端知道要不要刷新角标
        int updated = messageMapper.markRead(me.getId(), peer.getId());

        Map<String, Object> peerInfo = new LinkedHashMap<>();
        peerInfo.put("id", peer.getId());
        peerInfo.put("name", nameOr(peer.getName()));
        peerInfo.put("role", peer.getRole());
        peerInfo.put("roleText", roleText(peer.getRole()));
        peerInfo.put("status", peer.getStatus());

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("peer", peerInfo);
        data.put("messages", messages);
        data.put("page", p);
        data.put("size", s);
        data.put("total", total);
        data.put("hasMore", (long) p * s < total);
        data.put("readUpdated", updated);
        return data;
    }

    /**
     * 发消息
     *
     * @param body { toUserId, content, productId }，productId 只是上下文，可为空
     */
    public Map<String, Object> send(String userId, Map<String, Object> body) {
        User me = requireUser(userId);
        if (body == null) {
            throw new BusinessException("请求参数不能为空");
        }

        String to = text(body.get("toUserId"));
        if (to.isEmpty()) {
            throw new BusinessException("请选择聊天对象");
        }
        if (to.equals(me.getId())) {
            throw new BusinessException("不能给自己发消息");
        }

        User peer = userMapper.selectById(to);
        if (peer == null) {
            throw new BusinessException("对方账号不存在或已注销");
        }
        if (peer.getStatus() != null && peer.getStatus() == 0) {
            throw new BusinessException("对方账号已被禁用，暂时无法发送消息");
        }

        // 预约聊天约束：两人之间若存在「已结束的预约」且没有「进行中的预约」，
        // 说明本次咨询所依据的预约已经到期/完成，自动停止继续聊天。
        int active = appointMapper.countActiveBetween(me.getId(), peer.getId());
        if (active == 0) {
            int ended = appointMapper.countEndedBetween(me.getId(), peer.getId());
            if (ended > 0) {
                throw new BusinessException("该预约已结束，聊天已停止");
            }
        }

        String content = text(body.get("content"));
        if (content.isEmpty()) {
            throw new BusinessException("消息内容不能为空");
        }
        if (content.length() > MAX_LENGTH) {
            throw new BusinessException("单条消息不能超过 " + MAX_LENGTH + " 字");
        }

        // 商品上下文只在商品仍存在时才保留，商品被删除后不影响消息本身
        String productId = text(body.get("productId"));
        Product product = null;
        if (!productId.isEmpty()) {
            product = productMapper.selectById(productId);
            if (product == null) {
                productId = "";
            }
        }

        Message message = new Message();
        message.setId(IdUtil.next("M"));
        message.setSenderId(me.getId());
        message.setReceiverId(peer.getId());
        message.setProductId(productId.isEmpty() ? null : productId);
        message.setContent(content);
        message.setType(1);
        message.setStatus(0);
        message.setCreatedAt(LocalDateTime.now());
        messageMapper.insert(message);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", message.getId());
        data.put("fromMe", true);
        data.put("content", content);
        data.put("timeText", timeText(message.getCreatedAt()));
        data.put("dateText", dateText(message.getCreatedAt()));
        data.put("productId", message.getProductId());
        data.put("productName", product == null ? null : product.getName());
        return data;
    }

    /**
     * 标记某个会话已读
     *
     * @param body { peerId }
     */
    public Map<String, Object> markRead(String userId, Map<String, Object> body) {
        User me = requireUser(userId);
        String peerId = body == null ? "" : text(body.get("peerId"));
        if (peerId.isEmpty()) {
            throw new BusinessException("请选择会话");
        }
        int updated = messageMapper.markRead(me.getId(), peerId);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("updated", updated);
        data.put("totalUnread", messageMapper.countUnread(me.getId()));
        return data;
    }

    /**
     * 删除会话（单边软删除）：只把「我」这一边的聊天记录隐藏，对方不受影响。
     *
     * @param peerId 对话对象用户ID
     */
    public Map<String, Object> deleteThread(String userId, String peerId) {
        User me = requireUser(userId);
        String target = text(peerId);
        if (target.isEmpty()) {
            throw new BusinessException("请选择要删除的会话");
        }
        if (target.equals(me.getId())) {
            throw new BusinessException("不能删除和自己的会话");
        }

        int a = messageMapper.deleteByUser(me.getId(), target);
        int b = messageMapper.deleteByUserReceiver(me.getId(), target);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("deleted", a + b);
        data.put("totalUnread", messageMapper.countUnread(me.getId()));
        return data;
    }

    /**
     * 删除单条消息（单边软删除）：只删「我」这一视角，对方不受影响。
     *
     * @param messageId 消息ID
     */
    public Map<String, Object> deleteMessage(String userId, String messageId) {
        User me = requireUser(userId);
        String mid = text(messageId);
        if (mid.isEmpty()) {
            throw new BusinessException("请选择要删除的消息");
        }

        int updated = messageMapper.deleteMessageById(me.getId(), mid);
        if (updated == 0) {
            throw new BusinessException("消息不存在或无权删除");
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("deleted", updated);
        data.put("totalUnread", messageMapper.countUnread(me.getId()));
        return data;
    }

    /**
     * 未读总数，导航栏角标用
     *
     * 这个接口不抛「请先登录」——角标是静默查询，没登录就直接返回 0，
     * 否则每个未登录页面都会弹一次提示。
     */
    public Map<String, Object> unread(String userId) {
        Map<String, Object> data = new LinkedHashMap<>();
        if (userId == null || userId.isBlank()) {
            data.put("count", 0);
            return data;
        }
        User user = userMapper.selectById(userId.trim());
        if (user == null || (user.getStatus() != null && user.getStatus() == 0)) {
            data.put("count", 0);
            return data;
        }
        data.put("count", messageMapper.countUnread(user.getId()));
        return data;
    }

    /**
     * 新消息提醒，前端弹窗用
     *
     * 分两类：
     * 1. 预约通知（type=4 预约发起 / type=5 预约时间到）：用「未读状态」控制，不依赖游标。
     *    每次轮询都查未读的预约通知，查出来就弹、并标记已读——这样专家离线期间
     *    错过的预约提醒，登录后第一次轮询就会补弹出来，且不会重复弹。
     * 2. 普通聊天消息：走游标机制。首次不带游标时定基线（返回空），避免刷新把历史
     *    未读普通消息重弹一遍；之后只返回游标之后的新消息。
     *
     * @param cursorTime 上一轮返回的游标时间（ISO），可为空
     * @param cursorId   上一轮返回的游标消息ID，可为空串
     */
    public Map<String, Object> notice(String userId, String cursorTime, String cursorId) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("items", new ArrayList<>());
        data.put("cursorTime", null);
        data.put("cursorId", "");
        data.put("unread", 0);

        // 静默接口：和未读角标一样，没登录就返回空，不抛「请先登录」
        if (userId == null || userId.isBlank()) {
            return data;
        }
        User me = userMapper.selectById(userId.trim());
        if (me == null || (me.getStatus() != null && me.getStatus() == 0)) {
            return data;
        }

        // 惰性触发「预约时间到」提醒：把到时间但没提醒过的预约转成通知消息，
        // 这样专家在线时，本轮/下一轮 notice 就会把提醒带到右上角。
        appointService.remindDue();

        List<Map<String, Object>> items = new ArrayList<>();

        // 1. 预约通知：查未读的 type=4/5，弹完标记已读，避免重复弹
        List<Message> appointNotices = messageMapper.selectUnreadAppointNotices(me.getId());
        for (Message m : appointNotices) {
            items.add(buildNoticeItem(m));
        }
        if (!appointNotices.isEmpty()) {
            messageMapper.markAppointNoticesRead(me.getId());
        }

        // 2. 普通聊天消息：游标机制
        LocalDateTime since = parseCursor(cursorTime);
        LocalDateTime cursor;
        String cursorMsgId;

        if (since == null) {
            // 首次：只定基线，不弹历史普通消息
            cursor = LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS);
            cursorMsgId = "";
        } else {
            cursor = since;
            cursorMsgId = text(cursorId);
            List<Message> rows = messageMapper.selectReceivedSince(me.getId(), since, cursorMsgId, NOTICE_LIMIT);
            for (Message m : rows) {
                items.add(buildNoticeItem(m));
            }
            if (!rows.isEmpty()) {
                Message last = rows.get(rows.size() - 1);
                cursor = last.getCreatedAt();
                cursorMsgId = last.getId();
            }
        }

        data.put("items", items);
        data.put("cursorTime", cursor == null ? null : cursor.format(ISO));
        data.put("cursorId", cursorMsgId == null ? "" : cursorMsgId);
        data.put("unread", messageMapper.countUnread(me.getId()));
        return data;
    }

    /**
     * 把一条消息组装成弹窗条目，带 type 供前端区分点击行为：
     * type=4（预约发起）→ 前端跳「我的预约」；type=5（时间到）→ 前端开聊天框。
     */
    private Map<String, Object> buildNoticeItem(Message m) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", m.getId());
        item.put("peerId", m.getPeerId());
        item.put("peerName", nameOr(m.getPeerName()));
        item.put("peerRole", m.getPeerRole());
        item.put("peerRoleText", roleText(m.getPeerRole()));
        item.put("content", m.getContent());
        item.put("type", m.getType() == null ? 0 : m.getType());
        item.put("timeText", timeText(m.getCreatedAt()));
        item.put("createdAt", m.getCreatedAt() == null ? null : m.getCreatedAt().format(ISO));
        item.put("productId", m.getProductId());
        item.put("productName", m.getProductName());
        return item;
    }

    /* ---------------- 工具 ---------------- */

    /**
     * 解析前端传回的游标时间，格式不对就当作没有游标，重新定基线
     */
    private LocalDateTime parseCursor(String raw) {
        String value = text(raw);
        if (value.isEmpty()) {
            return null;
        }
        try {
            return LocalDateTime.parse(value, ISO);
        } catch (Exception e) {
            return null;
        }
    }

    private User requireUser(String userId) {
        if (userId == null || userId.isBlank()) {
            throw new BusinessException("请先登录");
        }
        User user = userMapper.selectById(userId.trim());
        if (user == null) {
            throw new BusinessException("登录状态已失效，请重新登录");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException("该账号已被禁用，请联系平台管理员");
        }
        return user;
    }

    private String text(Object raw) {
        return raw == null ? "" : String.valueOf(raw).trim();
    }

    private String nameOr(String name) {
        return name == null || name.isBlank() ? "平台用户" : name;
    }

    private String roleText(String role) {
        if (role == null) {
            return "用户";
        }
        switch (role) {
            case "FARMER":
                return "农户";
            case "INVESTOR":
                return "投资方";
            case "FUNDER":
                return "资金方";
            case "EXPERT":
                return "农业专家";
            case "ADMIN":
                return "管理员";
            default:
                return "用户";
        }
    }

    /**
     * 会话列表里的时间：今天只显示时分，昨天加「昨天」，再往前显示月日
     */
    private String timeText(LocalDateTime time) {
        if (time == null) {
            return "";
        }
        LocalDate today = LocalDate.now();
        LocalDate day = time.toLocalDate();
        if (day.equals(today)) {
            return time.format(HM);
        }
        if (day.equals(today.minusDays(1))) {
            return "昨天 " + time.format(HM);
        }
        if (day.getYear() == today.getYear()) {
            return time.format(MD) + " " + time.format(HM);
        }
        return time.format(FULL) + " " + time.format(HM);
    }

    /**
     * 聊天区里的日期分隔：今天 / 昨天 / 2026-11-09
     */
    private String dateText(LocalDateTime time) {
        if (time == null) {
            return "";
        }
        LocalDate today = LocalDate.now();
        LocalDate day = time.toLocalDate();
        if (day.equals(today)) {
            return "今天";
        }
        if (day.equals(today.minusDays(1))) {
            return "昨天";
        }
        return time.format(FULL);
    }
}
