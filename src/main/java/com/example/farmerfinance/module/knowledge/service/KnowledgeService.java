package com.example.farmerfinance.module.knowledge.service;

import com.example.farmerfinance.common.exception.BusinessException;
import com.example.farmerfinance.common.util.IdUtil;
import com.example.farmerfinance.module.comment.mapper.CommentMapper;
import com.example.farmerfinance.module.knowledge.entity.AgcKnowledge;
import com.example.farmerfinance.module.knowledge.mapper.AgcKnowledgeMapper;
import com.example.farmerfinance.module.user.entity.User;
import com.example.farmerfinance.module.user.mapper.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 农业知识业务
 *
 * 设计要点：
 * 1. 只有农业专家（EXPERT）能发布、修改、删除，农户与投资方只能阅读
 * 2. 草稿只有作者自己看得到，别人打开详情一律按「不存在」处理
 * 3. 浏览量只在非作者阅读时 +1，作者自己刷新不会刷高数据
 * 4. 作者名与分类在列表里联表带出，前端不用再查一次
 */
@Service
public class KnowledgeService {

    /** 表设计里的四个固定分类，前端色块、编辑页选项都以这个为准 */
    public static final List<String> CATEGORIES = List.of("种植技术", "养殖技术", "政策资讯", "市场行情");

    private static final int PUBLISHED = 1;

    private static final int DRAFT = 0;

    private static final int MAX_TITLE = 100;

    private static final int MIN_CONTENT = 10;

    private static final int MAX_CONTENT = 20000;

    private static final int MAX_SIZE = 20;

    private final AgcKnowledgeMapper knowledgeMapper;

    private final UserMapper userMapper;

    /** 删除文章时顺带清理评论区，避免留下孤立数据 */
    private final CommentMapper commentMapper;

    public KnowledgeService(AgcKnowledgeMapper knowledgeMapper,
                            UserMapper userMapper,
                            CommentMapper commentMapper) {
        this.knowledgeMapper = knowledgeMapper;
        this.userMapper = userMapper;
        this.commentMapper = commentMapper;
    }

    /**
     * 公开文章列表
     */
    public Map<String, Object> list(String category, String keyword, Integer page, Integer size) {
        return page(category, keyword, page, size, null, PUBLISHED);
    }

    /**
     * 我的文章：草稿 + 已发布 + 已下架，只有本人能看
     */
    public Map<String, Object> mine(String userId, Integer page, Integer size) {
        User me = requireExpert(userId);
        return page(null, null, page, size, me.getId(), null);
    }

    private Map<String, Object> page(String category,
                                     String keyword,
                                     Integer page,
                                     Integer size,
                                     String authorId,
                                     Integer status) {
        int p = page == null || page < 1 ? 1 : page;
        int s = size == null || size < 1 ? 8 : Math.min(size, MAX_SIZE);
        String cat = trim(category);
        String kw = trim(keyword);

        int total = knowledgeMapper.countPage(cat, kw, authorId, status);
        List<Map<String, Object>> rows = total == 0
                ? List.of()
                : knowledgeMapper.selectPage(cat, kw, authorId, status, (p - 1) * s, s);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("items", rows);
        data.put("total", total);
        data.put("page", p);
        data.put("size", s);
        data.put("hasMore", p * s < total);
        return data;
    }

    /**
     * 分类入口：四个分类都返回，没有文章的补 0，前端色块不会缺块
     */
    public Map<String, Object> categories() {
        Map<String, Integer> found = new LinkedHashMap<>();
        for (Map<String, Object> row : knowledgeMapper.selectCategoryCounts()) {
            Object key = row.get("category");
            if (key != null) {
                found.put(String.valueOf(key), intOf(row.get("count")));
            }
        }
        List<Map<String, Object>> items = new ArrayList<>(CATEGORIES.size());
        int total = 0;
        for (String c : CATEGORIES) {
            int n = found.getOrDefault(c, 0);
            total += n;
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("category", c);
            item.put("count", n);
            items.add(item);
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("items", items);
        data.put("total", total);
        return data;
    }

    public Map<String, Object> hot(Integer limit) {
        int n = limit == null || limit < 1 ? 5 : Math.min(limit, 10);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("items", knowledgeMapper.selectHot(n));
        return data;
    }

    public Map<String, Object> experts(Integer limit) {
        int n = limit == null || limit < 1 ? 5 : Math.min(limit, 10);
        List<Map<String, Object>> rows = knowledgeMapper.selectExpertRank(n);
        for (Map<String, Object> row : rows) {
            row.put("articleCount", intOf(row.get("articleCount")));
            row.put("viewSum", intOf(row.get("viewSum")));
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("items", rows);
        return data;
    }

    /**
     * 详情：草稿/下架只对作者本人开放，其他人按不存在处理
     */
    @Transactional
    public Map<String, Object> detail(String id, String userId) {
        String kid = trim(id);
        if (kid.isEmpty()) {
            throw new BusinessException(404, "文章不存在");
        }
        Map<String, Object> row = knowledgeMapper.selectDetail(kid);
        if (row == null) {
            throw new BusinessException(404, "文章不存在");
        }
        User me = userMapper.selectById(userId);
        boolean owner = me != null && me.getId().equals(String.valueOf(row.get("authorId")));
        int status = intOf(row.get("status"));
        if (status != PUBLISHED && !owner) {
            throw new BusinessException(404, "文章不存在");
        }

        if (status == PUBLISHED && !owner) {
            knowledgeMapper.increaseView(kid);
            row.put("viewCount", intOf(row.get("viewCount")) + 1);
        }

        Map<String, Object> author = new LinkedHashMap<>();
        author.put("id", row.get("authorId"));
        author.put("name", row.get("authorName"));
        author.put("role", row.get("authorRole"));
        author.put("location", row.get("authorLocation"));
        author.put("intro", row.get("authorIntro"));

        row.remove("authorLocation");
        row.remove("authorIntro");
        row.put("author", author);
        row.put("isOwner", owner);
        row.put("statusText", statusText(status));
        row.put("related", knowledgeMapper.selectRelated(String.valueOf(row.get("category")), kid, 4));
        return row;
    }

    /**
     * 发布 / 存草稿
     */
    public Map<String, Object> create(String userId, Map<String, Object> body) {
        User me = requireExpert(userId);
        AgcKnowledge k = new AgcKnowledge();
        k.setId(IdUtil.next("K"));
        k.setUserId(me.getId());
        k.setTitle(checkTitle(body.get("title")));
        k.setCategory(checkCategory(body.get("category")));
        k.setContent(checkContent(body.get("content")));
        k.setStatus(checkStatus(body.get("status"), DRAFT));
        knowledgeMapper.insert(k);
        return detail(k.getId(), me.getId());
    }

    public Map<String, Object> update(String userId, String id, Map<String, Object> body) {
        User me = requireExpert(userId);
        AgcKnowledge k = requireOwned(id, me.getId());
        k.setTitle(checkTitle(body.get("title")));
        k.setCategory(checkCategory(body.get("category")));
        k.setContent(checkContent(body.get("content")));
        k.setStatus(checkStatus(body.get("status"), k.getStatus() == null ? DRAFT : k.getStatus()));
        knowledgeMapper.update(k);
        return detail(k.getId(), me.getId());
    }

    @Transactional
    public void remove(String userId, String id) {
        User me = requireExpert(userId);
        AgcKnowledge k = requireOwned(id, me.getId());
        commentMapper.deleteByTarget("KNOWLEDGE", k.getId());
        knowledgeMapper.delete(k.getId());
    }

    private AgcKnowledge requireOwned(String id, String userId) {
        String kid = trim(id);
        if (kid.isEmpty()) {
            throw new BusinessException(404, "文章不存在");
        }
        AgcKnowledge k = knowledgeMapper.selectRaw(kid);
        if (k == null) {
            throw new BusinessException(404, "文章不存在");
        }
        if (!userId.equals(k.getUserId())) {
            throw new BusinessException(403, "只能修改自己发布的文章");
        }
        return k;
    }

    private User requireExpert(String userId) {
        User me = userMapper.selectById(userId);
        if (me == null) {
            throw new BusinessException(401, "请先登录");
        }
        if (!"EXPERT".equals(me.getRole())) {
            throw new BusinessException(403, "只有农业专家可以发布与维护知识文章");
        }
        return me;
    }

    private String checkTitle(Object raw) {
        String title = trim(raw);
        if (title.isEmpty()) {
            throw new BusinessException("请填写标题");
        }
        if (title.length() > MAX_TITLE) {
            throw new BusinessException("标题不能超过 " + MAX_TITLE + " 个字");
        }
        return title;
    }

    private String checkCategory(Object raw) {
        String category = trim(raw);
        if (!CATEGORIES.contains(category)) {
            throw new BusinessException("请选择文章分类");
        }
        return category;
    }

    private String checkContent(Object raw) {
        String content = raw == null ? "" : String.valueOf(raw).trim();
        if (content.length() < MIN_CONTENT) {
            throw new BusinessException("正文至少写 " + MIN_CONTENT + " 个字");
        }
        if (content.length() > MAX_CONTENT) {
            throw new BusinessException("正文不能超过 " + MAX_CONTENT + " 个字");
        }
        return content;
    }

    private Integer checkStatus(Object raw, int fallback) {
        String s = trim(raw);
        if (s.isEmpty()) {
            return fallback;
        }
        try {
            int v = Integer.parseInt(s);
            if (v != DRAFT && v != PUBLISHED) {
                throw new BusinessException("状态只能是草稿或已发布");
            }
            return v;
        } catch (NumberFormatException e) {
            throw new BusinessException("状态只能是草稿或已发布");
        }
    }

    private String statusText(int status) {
        return switch (status) {
            case DRAFT -> "草稿";
            case 2 -> "已下架";
            default -> "已发布";
        };
    }

    private static int intOf(Object raw) {
        if (raw == null) {
            return 0;
        }
        if (raw instanceof Number n) {
            return n.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(raw));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static String trim(Object raw) {
        return raw == null ? "" : String.valueOf(raw).trim();
    }
}
