package com.example.farmerfinance.module.announcement.service;

import com.example.farmerfinance.common.constant.UserRole;
import com.example.farmerfinance.common.exception.BusinessException;
import com.example.farmerfinance.common.util.IdUtil;
import com.example.farmerfinance.module.announcement.entity.Announcement;
import com.example.farmerfinance.module.announcement.mapper.AnnouncementMapper;
import com.example.farmerfinance.module.user.entity.User;
import com.example.farmerfinance.module.user.mapper.UserMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 平台公告业务
 *
 * 公告只能由管理员发布/编辑/删除；普通用户只能看「显示」状态的公告。
 * 身份从 X-User-Id 头对应的库里查，不信任前端传的身份。
 */
@Service
public class AnnouncementService {

    /** 列表一次返回的上限，公告量小，暂不分页 */
    private static final int LIST_LIMIT = 100;

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final AnnouncementMapper announcementMapper;
    private final UserMapper userMapper;

    public AnnouncementService(AnnouncementMapper announcementMapper, UserMapper userMapper) {
        this.announcementMapper = announcementMapper;
        this.userMapper = userMapper;
    }

    /**
     * 公开列表：只返回「显示」状态的公告，任何已登录角色可看
     */
    public List<Map<String, Object>> list() {
        List<Map<String, Object>> items = new ArrayList<>();
        for (Announcement a : announcementMapper.selectVisible(LIST_LIMIT)) {
            items.add(toItem(a));
        }
        return items;
    }

    /**
     * 管理端列表：全部公告（含隐藏），仅管理员
     */
    public List<Map<String, Object>> listAll(String userId) {
        requireAdmin(userId);
        List<Map<String, Object>> items = new ArrayList<>();
        for (Announcement a : announcementMapper.selectAll(LIST_LIMIT)) {
            items.add(toItem(a));
        }
        return items;
    }

    /**
     * 新建公告，仅管理员。入参：{ title, content, isTop, status }
     */
    public Map<String, Object> create(String userId, Map<String, Object> body) {
        User admin = requireAdmin(userId);

        String title = asText(body.get("title"));
        String content = asText(body.get("content"));
        if (title.isEmpty()) {
            throw new BusinessException("请填写公告标题");
        }
        if (title.length() > 100) {
            throw new BusinessException("公告标题不能超过 100 字");
        }
        if (content.isEmpty()) {
            throw new BusinessException("请填写公告内容");
        }
        if (content.length() > 2000) {
            throw new BusinessException("公告内容不能超过 2000 字");
        }

        Announcement a = new Announcement();
        a.setId(IdUtil.next("N"));
        a.setTitle(title);
        a.setContent(content);
        a.setIsTop(asFlag(body.get("isTop")));
        a.setStatus(asStatus(body.get("status")));
        a.setPublisherId(admin.getId());
        a.setCreatedAt(LocalDateTime.now());
        announcementMapper.insert(a);

        return toItem(announcementMapper.selectById(a.getId()));
    }

    /**
     * 编辑公告，仅管理员。入参同新建，可整体覆盖或局部更新
     */
    public Map<String, Object> update(String userId, String id, Map<String, Object> body) {
        requireAdmin(userId);

        Announcement exist = announcementMapper.selectById(trim(id));
        if (exist == null) {
            throw new BusinessException("公告不存在或已被删除");
        }

        String title = asText(body.get("title"));
        String content = asText(body.get("content"));
        if (title.isEmpty()) {
            throw new BusinessException("请填写公告标题");
        }
        if (title.length() > 100) {
            throw new BusinessException("公告标题不能超过 100 字");
        }
        if (content.isEmpty()) {
            throw new BusinessException("请填写公告内容");
        }
        if (content.length() > 2000) {
            throw new BusinessException("公告内容不能超过 2000 字");
        }

        exist.setTitle(title);
        exist.setContent(content);
        exist.setIsTop(asFlag(body.get("isTop")));
        exist.setStatus(asStatus(body.get("status")));
        exist.setUpdatedAt(LocalDateTime.now());
        announcementMapper.update(exist);

        return toItem(announcementMapper.selectById(exist.getId()));
    }

    /**
     * 删除公告，仅管理员
     */
    public void remove(String userId, String id) {
        requireAdmin(userId);
        Announcement exist = announcementMapper.selectById(trim(id));
        if (exist == null) {
            throw new BusinessException("公告不存在或已被删除");
        }
        announcementMapper.deleteById(exist.getId());
    }

    /* ---------------- 私有辅助 ---------------- */

    private Map<String, Object> toItem(Announcement a) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", a.getId());
        item.put("title", a.getTitle());
        item.put("content", a.getContent());
        item.put("isTop", a.getIsTop() != null && a.getIsTop() == 1);
        item.put("status", a.getStatus());
        item.put("publisherId", a.getPublisherId());
        item.put("publisherName", nameOr(a.getPublisherName()));
        item.put("createdAt", format(a.getCreatedAt()));
        item.put("updatedAt", format(a.getUpdatedAt()));
        return item;
    }

    private String format(LocalDateTime time) {
        return time == null ? "" : time.format(DT);
    }

    private String nameOr(String name) {
        return name == null || name.isBlank() ? "平台管理员" : name;
    }

    /** 置顶开关：true / 1 视为置顶，其余不置顶 */
    private int asFlag(Object v) {
        if (v == null) {
            return 0;
        }
        if (v instanceof Boolean) {
            return (Boolean) v ? 1 : 0;
        }
        if (v instanceof Number) {
            return ((Number) v).intValue() == 1 ? 1 : 0;
        }
        return "1".equals(v.toString()) || "true".equalsIgnoreCase(v.toString()) ? 1 : 0;
    }

    /** 显示状态：1 显示，其余按隐藏处理 */
    private int asStatus(Object v) {
        if (v == null) {
            return 0;
        }
        if (v instanceof Number) {
            return ((Number) v).intValue() == 1 ? 1 : 0;
        }
        return "1".equals(v.toString()) ? 1 : 0;
    }

    private String asText(Object v) {
        return v == null ? "" : v.toString().trim();
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }

    private User requireAdmin(String userId) {
        String id = trim(userId);
        if (id.isEmpty()) {
            throw new BusinessException("请先登录");
        }
        User user = userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException("登录状态已失效，请重新登录");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException("该账号已被禁用，请联系平台管理员");
        }
        if (!UserRole.ADMIN.equals(user.getRole())) {
            throw new BusinessException("只有管理员可以管理公告");
        }
        return user;
    }
}
