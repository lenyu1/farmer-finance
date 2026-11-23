package com.example.farmerfinance.module.appoint.service;

import com.example.farmerfinance.common.exception.BusinessException;
import com.example.farmerfinance.common.util.IdUtil;
import com.example.farmerfinance.module.appoint.entity.Appoint;
import com.example.farmerfinance.module.appoint.mapper.AppointMapper;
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
 * 预约业务
 *
 * 设计要点：
 * 1. 谁都可以预约专家（任意登录角色），但不能预约自己。
 * 2. 专家列表按「预约次数 * 1000 + 知识总阅读量」综合热度排序，领域从知识分类反推。
 * 3. 状态流转：0待确认 →（专家确认）1已确认 →（专家标记）2已完成；任意阶段可取消为 3已取消。
 * 4. 「开始聊天」的前置条件（已确认 + 时间到）由前端在返回数据里自行判断，这里只返回原始时间与状态。
 */
@Service
public class AppointService {

    /** 专家列表默认分页大小 */
    private static final int DEFAULT_SIZE = 12;

    private static final int MAX_SIZE = 50;

    /** 预约时长上限，单位分钟 */
    private static final int MAX_DURATION = 180;

    private static final int MAX_TOPIC = 100;

    private static final int MAX_REMARK = 200;

    /** 状态：待确认 / 已确认 / 已完成 / 已取消 */
    private static final int STATUS_PENDING = 0;
    private static final int STATUS_CONFIRMED = 1;
    private static final int STATUS_DONE = 2;
    private static final int STATUS_CANCELED = 3;

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final AppointMapper appointMapper;

    private final UserMapper userMapper;

    public AppointService(AppointMapper appointMapper, UserMapper userMapper) {
        this.appointMapper = appointMapper;
        this.userMapper = userMapper;
    }

    /**
     * 专家列表：领域筛选 + 关键词搜索 + 排序 + 分页
     */
    public Map<String, Object> experts(String category, String keyword, String sort, Integer page, Integer size) {
        int p = page == null || page < 1 ? 1 : page;
        int s = size == null || size < 1 ? DEFAULT_SIZE : Math.min(size, MAX_SIZE);

        int total = appointMapper.countExperts(trim(category), trim(keyword));
        List<Map<String, Object>> rows = total == 0
                ? List.of()
                : appointMapper.selectExperts(trim(category), trim(keyword), normalizeSort(sort), (p - 1) * s, s);

        for (Map<String, Object> row : rows) {
            row.put("appointCount", intOf(row.get("appointCount")));
            row.put("viewSum", intOf(row.get("viewSum")));
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("items", rows);
        data.put("total", total);
        data.put("page", p);
        data.put("size", s);
        data.put("hasMore", p * s < total);
        return data;
    }

    /**
     * 排行榜 Top N
     */
    public Map<String, Object> rank(Integer limit) {
        int n = limit == null || limit < 1 ? 5 : Math.min(limit, 10);
        List<Map<String, Object>> rows = appointMapper.selectRank(n);
        for (Map<String, Object> row : rows) {
            row.put("appointCount", intOf(row.get("appointCount")));
            row.put("viewSum", intOf(row.get("viewSum")));
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("items", rows);
        return data;
    }

    /**
     * 我发起的预约（预约人视角）
     */
    public Map<String, Object> my(String userId) {
        User me = requireUser(userId);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("items", wrapUserView(appointMapper.selectByUser(me.getId())));
        return data;
    }

    /**
     * 我收到的预约（专家视角）
     */
    public Map<String, Object> received(String userId) {
        User me = requireExpert(userId);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("items", wrapExpertView(appointMapper.selectByExpert(me.getId())));
        return data;
    }

    /**
     * 提交预约，任意登录角色均可
     */
    public Map<String, Object> create(String userId, Map<String, Object> body) {
        User me = requireUser(userId);
        if (body == null) {
            throw new BusinessException("请求参数不能为空");
        }

        String expertId = trim(body.get("expertId"));
        if (expertId.isEmpty()) {
            throw new BusinessException("请选择专家");
        }
        if (expertId.equals(me.getId())) {
            throw new BusinessException("不能预约自己");
        }
        User expert = userMapper.selectById(expertId);
        if (expert == null) {
            throw new BusinessException("专家不存在或已注销");
        }
        if (!"EXPERT".equals(expert.getRole())) {
            throw new BusinessException("只能预约农业专家");
        }

        LocalDateTime time = parseTime(trim(body.get("appointTime")));
        if (time == null) {
            throw new BusinessException("请选择预约时间");
        }
        if (!time.isAfter(LocalDateTime.now())) {
            throw new BusinessException("预约时间必须晚于当前时间");
        }

        int duration = intOf(body.get("duration"));
        if (duration <= 0) {
            duration = 30;
        }
        if (duration > MAX_DURATION) {
            throw new BusinessException("单次预约时长不能超过 " + MAX_DURATION + " 分钟");
        }

        String topic = trim(body.get("topic"));
        if (topic.length() > MAX_TOPIC) {
            throw new BusinessException("主题不能超过 " + MAX_TOPIC + " 个字");
        }
        String remark = trim(body.get("remark"));
        if (remark.length() > MAX_REMARK) {
            throw new BusinessException("备注不能超过 " + MAX_REMARK + " 个字");
        }

        Appoint appoint = new Appoint();
        appoint.setId(IdUtil.next("A"));
        appoint.setExpertId(expert.getId());
        appoint.setUserId(me.getId());
        appoint.setAppointTime(time);
        appoint.setEndTime(time.plusMinutes(duration));
        appoint.setDuration(duration);
        appoint.setTopic(topic.isEmpty() ? null : topic);
        appoint.setRemark(remark.isEmpty() ? null : remark);
        appointMapper.insert(appoint);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", appoint.getId());
        data.put("status", STATUS_PENDING);
        return data;
    }

    /**
     * 处理预约：专家确认(1)/完成(2)/拒绝(3)，预约人取消(3)
     *
     * @param body { status }，目标状态
     */
    public Map<String, Object> updateStatus(String userId, String id, Map<String, Object> body) {
        User me = requireUser(userId);
        String aid = trim(id);
        if (aid.isEmpty()) {
            throw new BusinessException("请选择预约");
        }
        Appoint appoint = appointMapper.selectById(aid);
        if (appoint == null) {
            throw new BusinessException("预约不存在");
        }

        int target = body == null ? -1 : intOf(body.get("status"));
        if (target != STATUS_CONFIRMED && target != STATUS_DONE && target != STATUS_CANCELED) {
            throw new BusinessException("无效的状态");
        }

        boolean isExpert = appoint.getExpertId().equals(me.getId());
        boolean isUser = appoint.getUserId().equals(me.getId());
        if (!isExpert && !isUser) {
            throw new BusinessException(403, "无权处理该预约");
        }

        int current = appoint.getStatus() == null ? STATUS_PENDING : appoint.getStatus();
        // 专家只能确认待确认的，或把已确认标记为完成，或拒绝待确认的
        if (isExpert) {
            if (target == STATUS_CONFIRMED && current != STATUS_PENDING) {
                throw new BusinessException("只能确认待确认的预约");
            }
            if (target == STATUS_DONE && current != STATUS_CONFIRMED) {
                throw new BusinessException("只能将已确认的预约标记为完成");
            }
            if (target == STATUS_CANCELED && current != STATUS_PENDING) {
                throw new BusinessException("只能拒绝待确认的预约");
            }
        }
        // 预约人只能取消待确认或已确认的预约
        if (isUser) {
            if (target != STATUS_CANCELED) {
                throw new BusinessException("预约人只能取消预约");
            }
            if (current == STATUS_DONE || current == STATUS_CANCELED) {
                throw new BusinessException("该预约已结束，无法取消");
            }
        }

        appointMapper.updateStatus(appoint.getId(), target);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", appoint.getId());
        data.put("status", target);
        return data;
    }

    /* ---------------- 视图包装 ---------------- */

    private List<Map<String, Object>> wrapUserView(List<Appoint> rows) {
        List<Map<String, Object>> items = new ArrayList<>(rows.size());
        for (Appoint a : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", a.getId());
            item.put("expertId", a.getExpertId());
            item.put("expertName", a.getExpertName() == null ? "专家" : a.getExpertName());
            item.put("expertLocation", a.getExpertLocation() == null ? "" : a.getExpertLocation());
            item.put("appointTime", fmt(a.getAppointTime()));
            item.put("appointTimeRaw", a.getAppointTime() == null ? null : a.getAppointTime().toString());
            item.put("duration", a.getDuration());
            item.put("topic", a.getTopic() == null ? "" : a.getTopic());
            item.put("remark", a.getRemark() == null ? "" : a.getRemark());
            item.put("status", a.getStatus());
            item.put("statusText", statusText(a.getStatus()));
            items.add(item);
        }
        return items;
    }

    private List<Map<String, Object>> wrapExpertView(List<Appoint> rows) {
        List<Map<String, Object>> items = new ArrayList<>(rows.size());
        for (Appoint a : rows) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", a.getId());
            item.put("userId", a.getUserId());
            item.put("userName", a.getUserName() == null ? "用户" : a.getUserName());
            item.put("userRole", a.getUserRole());
            item.put("userRoleText", roleText(a.getUserRole()));
            item.put("userLocation", a.getUserLocation() == null ? "" : a.getUserLocation());
            item.put("appointTime", fmt(a.getAppointTime()));
            item.put("appointTimeRaw", a.getAppointTime() == null ? null : a.getAppointTime().toString());
            item.put("duration", a.getDuration());
            item.put("topic", a.getTopic() == null ? "" : a.getTopic());
            item.put("remark", a.getRemark() == null ? "" : a.getRemark());
            item.put("status", a.getStatus());
            item.put("statusText", statusText(a.getStatus()));
            items.add(item);
        }
        return items;
    }

    /* ---------------- 工具 ---------------- */

    private String normalizeSort(String sort) {
        String s = trim(sort);
        if ("appoint".equals(s) || "view".equals(s)) {
            return s;
        }
        return "hot";
    }

    private User requireUser(String userId) {
        if (userId == null || userId.isBlank()) {
            throw new BusinessException(401, "请先登录");
        }
        User user = userMapper.selectById(userId.trim());
        if (user == null) {
            throw new BusinessException(401, "登录状态已失效，请重新登录");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException("该账号已被禁用，请联系平台管理员");
        }
        return user;
    }

    private User requireExpert(String userId) {
        User me = requireUser(userId);
        if (!"EXPERT".equals(me.getRole())) {
            throw new BusinessException(403, "只有农业专家可以查看收到的预约");
        }
        return me;
    }

    private LocalDateTime parseTime(String raw) {
        if (raw.isEmpty()) {
            return null;
        }
        try {
            return LocalDateTime.parse(raw.replace(" ", "T"));
        } catch (Exception e) {
            return null;
        }
    }

    private String fmt(LocalDateTime time) {
        return time == null ? "" : time.format(DT);
    }

    private String statusText(Integer status) {
        if (status == null) {
            return "待确认";
        }
        return switch (status) {
            case STATUS_CONFIRMED -> "已确认";
            case STATUS_DONE -> "已完成";
            case STATUS_CANCELED -> "已取消";
            default -> "待确认";
        };
    }

    private String roleText(String role) {
        if (role == null) {
            return "用户";
        }
        return switch (role) {
            case "FARMER" -> "农户";
            case "INVESTOR" -> "投资方";
            case "FUNDER" -> "资金方";
            case "EXPERT" -> "农业专家";
            case "ADMIN" -> "管理员";
            default -> "用户";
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
