package com.example.farmerfinance.module.comment.service;

import com.example.farmerfinance.common.exception.BusinessException;
import com.example.farmerfinance.common.util.IdUtil;
import com.example.farmerfinance.module.comment.entity.Comment;
import com.example.farmerfinance.module.comment.mapper.CommentMapper;
import com.example.farmerfinance.module.knowledge.entity.AgcKnowledge;
import com.example.farmerfinance.module.knowledge.mapper.AgcKnowledgeMapper;
import com.example.farmerfinance.module.product.entity.Product;
import com.example.farmerfinance.module.product.mapper.ProductMapper;
import com.example.farmerfinance.module.user.entity.User;
import com.example.farmerfinance.module.user.mapper.UserMapper;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 评论业务
 *
 * 设计要点：
 * 1. 评论不设审核，提交即显示（与后台「评论审核」不做保持一致）
 * 2. 同一用户对同一件商品只保留一条，重复提交会被拦下，可删除后重评
 * 3. 只有买过该商品、且订单已完成（order_status=3）的买家才能评价
 * 4. 农户不能评价自己发布的货源，避免自评刷分
 * 5. 只能删除自己的评论
 *
 * 知识文章（KNOWLEDGE）走的是「讨论」而不是「评价」，差别有三点：
 * 1. 不评分、不限一人一条，可以反复补充
 * 2. 只对已发布的文章开放，草稿与下架文章不接受讨论
 * 3. 文章作者可以清理自己文章下的讨论，方便专家维护评论区
 */
@Service
public class CommentService {

    /** 目前只开放商品评论，知识和订单后续直接复用 */
    private static final List<String> TARGET_TYPES = List.of("PRODUCT", "KNOWLEDGE", "ORDER");

    private static final int MAX_CONTENT = 300;

    /** 知识讨论没有评分，允许写得比商品评价长一些（表字段为 500） */
    private static final int MAX_TOPIC_CONTENT = 500;

    private static final int MAX_SIZE = 50;

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final CommentMapper commentMapper;
    private final UserMapper userMapper;
    private final ProductMapper productMapper;
    private final AgcKnowledgeMapper knowledgeMapper;

    public CommentService(CommentMapper commentMapper,
                          UserMapper userMapper,
                          ProductMapper productMapper,
                          AgcKnowledgeMapper knowledgeMapper) {
        this.commentMapper = commentMapper;
        this.userMapper = userMapper;
        this.productMapper = productMapper;
        this.knowledgeMapper = knowledgeMapper;
    }

    /**
     * 评论列表 + 评分统计
     *
     * @param userId 可以为空，登录了才会带出「我的评价」
     */
    public Map<String, Object> list(String targetType, String targetId,
                                    Integer page, Integer size, String userId) {
        String type = normalizeType(targetType);
        String id = requireTarget(type, targetId);

        int p = page == null || page < 1 ? 1 : page;
        int s = size == null || size < 1 ? 10 : Math.min(size, MAX_SIZE);

        int total = commentMapper.countByTarget(type, id);
        List<Comment> rows = total == 0
                ? List.of()
                : commentMapper.selectByTarget(type, id, (p - 1) * s, s);

        List<Integer> scores = commentMapper.selectScores(type, id);
        int[] dist = new int[5];
        int sum = 0;
        for (Integer score : scores) {
            if (score != null && score >= 1 && score <= 5) {
                dist[score - 1]++;
                sum += score;
            }
        }
        BigDecimal avg = scores.isEmpty() || sum == 0
                ? BigDecimal.ZERO
                : BigDecimal.valueOf(sum).divide(BigDecimal.valueOf(scores.size()), 1, RoundingMode.HALF_UP);

        List<Map<String, Object>> list = new ArrayList<>(rows.size());
        for (Comment c : rows) {
            list.add(toItem(c, userId));
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("list", list);
        data.put("total", total);
        data.put("page", p);
        data.put("size", s);
        data.put("hasMore", (long) p * s < total);
        data.put("avgScore", avg);
        data.put("scoreCount", scores.size());
        data.put("dist", dist);

        // 商品评价一人一条，需要回带「我的评价」；知识讨论可以发多条，不回带
        Comment mine = null;
        if ("PRODUCT".equals(type) && userId != null && !userId.isBlank()) {
            mine = commentMapper.selectByUserAndTarget(userId.trim(), type, id);
            if (mine != null && mine.getUserName() == null) {
                // 单表查询没有带出昵称，这里补一次，避免「我的评价」显示匿名
                User author = userMapper.selectById(mine.getUserId());
                if (author != null) {
                    mine.setUserName(author.getName());
                    mine.setUserRole(author.getRole());
                }
            }
        }
        data.put("mine", mine == null ? null : toItem(mine, userId));
        putCanComment(data, type, id, userId);
        return data;
    }

    /**
     * 发表评论
     *
     * @param body { targetType, targetId, content, score }
     */
    public Map<String, Object> add(String userId, Map<String, Object> body) {
        User user = requireUser(userId);
        if (body == null) {
            throw new BusinessException("请求参数不能为空");
        }

        String type = normalizeType(text(body.get("targetType")));
        String targetId = requireTarget(type, text(body.get("targetId")));

        String content = text(body.get("content"));
        boolean topic = "KNOWLEDGE".equals(type);
        if (content.isEmpty()) {
            throw new BusinessException(topic ? "请填写评论内容" : "请填写评价内容");
        }
        int maxContent = topic ? MAX_TOPIC_CONTENT : MAX_CONTENT;
        if (content.length() > maxContent) {
            throw new BusinessException((topic ? "评论" : "评价") + "内容不能超过 " + maxContent + " 字");
        }

        // 知识讨论不打分，忽略前端传来的 score
        Integer score = topic ? null : parseScore(body.get("score"));

        if ("PRODUCT".equals(type)) {
            Product product = productMapper.selectById(targetId);
            if (product == null) {
                throw new BusinessException("商品不存在或已删除");
            }
            if (user.getId().equals(product.getUserId())) {
                throw new BusinessException("不能评价自己发布的货源");
            }
            // 只有买过并且订单已完成的买家才能评价，防止没买过的人刷评分
            if (commentMapper.countFinishedOrders(user.getId(), targetId) == 0) {
                throw new BusinessException("购买并完成该商品的订单后才能评价");
            }
        }

        // 商品评价一人一条；知识讨论允许同一个人多次补充
        if (!topic) {
            Comment exists = commentMapper.selectByUserAndTarget(user.getId(), type, targetId);
            if (exists != null) {
                throw new BusinessException("你已经评价过了，可删除原评价后重新提交");
            }
        }

        Comment c = new Comment();
        c.setId(IdUtil.next("M"));
        c.setUserId(user.getId());
        c.setTargetType(type);
        c.setTargetId(targetId);
        c.setContent(content);
        c.setScore(score);
        c.setParentId(null);
        c.setStatus(1);
        c.setCreatedAt(LocalDateTime.now());
        commentMapper.insert(c);

        c.setUserName(user.getName());
        c.setUserRole(user.getRole());
        return toItem(c, user.getId());
    }

    /**
     * 删除评论
     *
     * 本人可以删自己的；知识文章的作者可以清理自己文章下的讨论。
     *
     * @return 按对象类型给出不同的提示语，交给 Controller 作为返回消息
     */
    public String remove(String userId, String commentId) {
        User user = requireUser(userId);
        if (commentId == null || commentId.isBlank()) {
            throw new BusinessException("请选择要删除的评价");
        }
        Comment c = commentMapper.selectById(commentId.trim());
        if (c == null) {
            throw new BusinessException("评价不存在或已删除");
        }
        boolean topic = "KNOWLEDGE".equals(c.getTargetType());
        if (!user.getId().equals(c.getUserId())) {
            if (topic && isArticleAuthor(user.getId(), c.getTargetId())) {
                // 文章作者清理自己文章下的讨论
                commentMapper.deleteAsAuthor(c.getId());
                return "评论已移除";
            }
            throw new BusinessException(topic ? "只能删除自己的评论" : "只能删除自己的评价");
        }
        commentMapper.deleteById(c.getId(), user.getId());
        return topic ? "评论已删除" : "评价已删除";
    }

    /* ---------------- 校验与工具 ---------------- */

    /**
     * 给列表结果补上「当前用户能不能评价」以及不能评价的原因
     * 前端据此决定是显示评价表单、还是显示一行说明，避免用户填完才被拒
     */
    private void putCanComment(Map<String, Object> data, String type, String targetId, String userId) {
        boolean can;
        String reason = "";
        if (userId == null || userId.isBlank()) {
            can = false;
            reason = "KNOWLEDGE".equals(type)
                    ? "登录后可以参与讨论"
                    : "登录后购买并完成订单即可评价";
        } else if (!"PRODUCT".equals(type)) {
            can = true;
        } else {
            Product product = productMapper.selectById(targetId);
            if (product != null && userId.trim().equals(product.getUserId())) {
                can = false;
                reason = "这是你发布的货源，不能评价自己的商品";
            } else if (commentMapper.countFinishedOrders(userId.trim(), targetId) == 0) {
                can = false;
                reason = "购买并完成该商品的订单后才能评价";
            } else {
                can = true;
            }
        }
        data.put("canComment", can);
        data.put("canCommentReason", reason);
    }

    private Map<String, Object> toItem(Comment c, String currentUserId) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", c.getId());
        item.put("userId", c.getUserId());
        item.put("userName", c.getUserName() == null ? "匿名用户" : c.getUserName());
        item.put("userRole", c.getUserRole());
        item.put("content", c.getContent());
        item.put("score", c.getScore());
        item.put("time", c.getCreatedAt() == null ? "" : c.getCreatedAt().format(DT));
        item.put("mine", currentUserId != null && currentUserId.trim().equals(c.getUserId()));
        return item;
    }

    private String normalizeType(String raw) {
        String type = raw == null ? "" : raw.trim().toUpperCase();
        if (!TARGET_TYPES.contains(type)) {
            throw new BusinessException("评论对象类型不正确");
        }
        return type;
    }

    private String requireTarget(String type, String targetId) {
        if (targetId == null || targetId.isBlank()) {
            throw new BusinessException("请选择要评论的对象");
        }
        String id = targetId.trim();
        if ("PRODUCT".equals(type) && productMapper.selectById(id) == null) {
            throw new BusinessException("商品不存在或已删除");
        }
        if ("KNOWLEDGE".equals(type)) {
            // 草稿与已下架的文章不开放讨论，与详情页的可见性保持一致
            AgcKnowledge article = knowledgeMapper.selectRaw(id);
            if (article == null || article.getStatus() == null || article.getStatus() != 1) {
                throw new BusinessException(404, "文章不存在或已下架");
            }
        }
        return id;
    }

    /** 当前用户是不是这篇文章的作者 */
    private boolean isArticleAuthor(String userId, String articleId) {
        if (userId == null || articleId == null) {
            return false;
        }
        AgcKnowledge article = knowledgeMapper.selectRaw(articleId);
        return article != null && userId.equals(article.getUserId());
    }

    private Integer parseScore(Object raw) {
        if (raw == null || String.valueOf(raw).isBlank()) {
            return null;
        }
        int score;
        try {
            score = Integer.parseInt(String.valueOf(raw).trim());
        } catch (NumberFormatException e) {
            throw new BusinessException("评分需为 1~5 的整数");
        }
        if (score < 1 || score > 5) {
            throw new BusinessException("评分需为 1~5 的整数");
        }
        return score;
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
}
