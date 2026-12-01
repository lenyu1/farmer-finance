package com.example.farmerfinance.module.appoint.service;

import com.example.farmerfinance.common.exception.BusinessException;
import com.example.farmerfinance.common.util.IdUtil;
import com.example.farmerfinance.module.appoint.entity.Appoint;
import com.example.farmerfinance.module.appoint.mapper.AppointMapper;
import com.example.farmerfinance.module.message.entity.Message;
import com.example.farmerfinance.module.message.mapper.MessageMapper;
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

    private final MessageMapper messageMapper;

    public AppointService(AppointMapper appointMapper, UserMapper userMapper, MessageMapper messageMapper) {
        this.appointMapper = appointMapper;
        this.userMapper = userMapper;
        this.messageMapper = messageMapper;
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
        autoExpire();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("items", wrapUserView(appointMapper.selectByUser(me.getId())));
        return data;
    }

    /**
     * 我收到的预约（专家视角）
     */
    public Map<String, Object> received(String userId) {
        User me = requireExpert(userId);
        autoExpire();
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("items", wrapExpertView(appointMapper.selectByExpert(me.getId())));
        return data;
    }

    /**
     * 惰性过期：查询预约前，先把「过了预约时间还没确认」的待确认预约自动取消，
     * 以及「过了结束时间」的已确认预约自动标记完成。这样无需常驻定时任务，
     * 只要有人打开预约列表，过期状态就会被刷新。
     */
    private void autoExpire() {
        appointMapper.expirePending();
        appointMapper.expireConfirmed();
    }

    /**
     * 「预约时间到」提醒（惰性触发）。
     *
     * 把「已确认、预约时间已到、还没提醒过」的预约找出来，给专家发一条系统通知
     * （type=0），并标记 reminded=1 防止重复提醒。
     *
     * 触发时机：由消息轮询（MessageService.notice）顺带调用——专家只要在线，
     * 前端每 8 秒轮询一次 notice，这里就会惰性把到时间的预约转成提醒消息，
     * 下一次轮询即可把这条提醒弹到右上角。无需常驻定时任务。
     */
    public void remindDue() {
        List<Appoint> due = appointMapper.selectDueUnreminded();
        for (Appoint a : due) {
            User expert = userMapper.selectById(a.getExpertId());
            if (expert == null) {
                // 专家已注销，直接标记已提醒，避免每次循环都查到这条
                appointMapper.markReminded(a.getId());
                continue;
            }
            String userRoleText = roleText(a.getUserRole());
            String name = nameOr(a.getUserName());
            String content = userRoleText + name + "向您预约的时间到了，请及时处理\n"
                    + "时间：" + timeRange(a.getAppointTime(), a.getEndTime()) + "\n"
                    + "主题：" + topicOr(a.getTopic());

            Message message = new Message();
            message.setId(IdUtil.next("M"));
            message.setSenderId(a.getUserId());
            message.setReceiverId(expert.getId());
            message.setProductId(null);
            message.setContent(content);
            message.setType(5);
            message.setStatus(0);
            message.setCreatedAt(LocalDateTime.now());
            messageMapper.insert(message);

            appointMapper.markReminded(a.getId());
        }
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

        // 结束时间
        LocalDateTime endTime = time.plusMinutes(duration);

        // 惰性清理：把已过期的预约先刷新掉，避免它们干扰下面的时间重合判断
        autoExpire();

        // 时间重合校验（仅待确认/已确认占用时间）：预约人自己的时间不能撞车
        if (appointMapper.countOverlapByUser(me.getId(), time, endTime) > 0) {
            throw new BusinessException("该时间段与你已有的预约冲突，请选择其他时间");
        }
        // 同一专家的时间也不能被重复占用
        if (appointMapper.countOverlapByExpert(expert.getId(), time, endTime) > 0) {
            throw new BusinessException("该专家在此时间段已被预约，请选择其他时间");
        }

        Appoint appoint = new Appoint();
        appoint.setId(IdUtil.next("A"));
        appoint.setExpertId(expert.getId());
        appoint.setUserId(me.getId());
        appoint.setAppointTime(time);
        appoint.setEndTime(endTime);
        appoint.setDuration(duration);
        appoint.setTopic(topic.isEmpty() ? null : topic);
        appoint.setRemark(remark.isEmpty() ? null : remark);
        appointMapper.insert(appoint);

        // 提交预约后，给专家发一条系统通知，专家在消息模块即可看到（未读角标 + 弹窗）
        notifyExpert(me, expert, appoint);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", appoint.getId());
        data.put("status", STATUS_PENDING);
        return data;
    }

    /**
     * 提交预约后向专家发一条预约发起通知（type=4）。
     *
     * 以预约人本人作为 sender，专家作为 receiver，这样消息能挂进专家消息中心的
     * 「会话」里（selectConversations 按 sender_id JOIN user），未读角标 +1，
     * 新消息弹窗也能弹出。前端弹窗点击跳「我的预约」。
     *
     * 文案为多行格式（弹窗显示前两行，消息中心显示完整）：
     *   农户李建国向您发起了预约，请及时处理
     *   时间：2026年-12月-01日 10点-10点30分
     *   主题：水稻病虫害防治
     *   备注：想请教防治方案
     */
    private void notifyExpert(User me, User expert, Appoint appoint) {
        String userRoleText = roleText(me.getRole());
        String content = userRoleText + nameOr(me.getName()) + "向您发起了预约，请及时处理\n"
                + "时间：" + timeRange(appoint.getAppointTime(), appoint.getEndTime()) + "\n"
                + "主题：" + topicOr(appoint.getTopic()) + "\n"
                + "备注：" + remarkOr(appoint.getRemark());

        Message message = new Message();
        message.setId(IdUtil.next("M"));
        message.setSenderId(me.getId());
        message.setReceiverId(expert.getId());
        message.setProductId(null);
        message.setContent(content);
        message.setType(4);
        message.setStatus(0);
        message.setCreatedAt(LocalDateTime.now());
        messageMapper.insert(message);
    }

    private String topicOr(String topic) {
        return topic == null || topic.isBlank() ? "无" : topic;
    }

    private String remarkOr(String remark) {
        return remark == null || remark.isBlank() ? "无" : remark;
    }

    /** 时间区间：2026年-12月-01日 10点-10点30分 */
    private String timeRange(LocalDateTime start, LocalDateTime end) {
        DateTimeFormatter d = DateTimeFormatter.ofPattern("yyyy年-MM月-dd日");
        DateTimeFormatter hm = DateTimeFormatter.ofPattern("H点mm分");
        String s = start == null ? "" : start.format(d) + " " + start.format(hm);
        String e = end == null ? "" : end.format(hm);
        return s + "-" + e;
    }

    private String nameOr(String name) {
        return name == null || name.isBlank() ? "平台用户" : name;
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

    /**
     * 删除预约记录（软删除）。
     *
     * 预约人删除只对自己隐藏（deleted_by_user=1），专家端仍可见并可删除；
     * 专家删除只对自己隐藏（deleted_by_expert=1），预约人端仍可见并可删除。
     * 只有当双方都删除后，才真正物理删除这条记录。
     */
    public Map<String, Object> delete(String userId, String id) {
        User me = requireUser(userId);
        String aid = trim(id);
        if (aid.isEmpty()) {
            throw new BusinessException("请选择预约");
        }
        Appoint appoint = appointMapper.selectById(aid);
        if (appoint == null) {
            throw new BusinessException("预约不存在");
        }
        boolean isExpert = appoint.getExpertId().equals(me.getId());
        boolean isUser = appoint.getUserId().equals(me.getId());
        if (!isExpert && !isUser) {
            throw new BusinessException(403, "无权删除该预约");
        }

        // 按身份打软删除标记（只影响自己这一侧）
        if (isUser) {
            appointMapper.markDeletedByUser(appoint.getId());
        } else {
            appointMapper.markDeletedByExpert(appoint.getId());
        }

        // 双方都删除了，物理删除记录
        boolean userDeleted = appoint.getDeletedByUser() != null && appoint.getDeletedByUser() == 1;
        boolean expertDeleted = appoint.getDeletedByExpert() != null && appoint.getDeletedByExpert() == 1;
        // 注意：当前操作方刚被标记，需把本次标记也算进去
        if (isUser) {
            userDeleted = true;
        } else {
            expertDeleted = true;
        }
        if (userDeleted && expertDeleted) {
            appointMapper.deleteById(appoint.getId());
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", appoint.getId());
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
            item.put("endTime", fmt(a.getEndTime()));
            item.put("endTimeRaw", a.getEndTime() == null ? null : a.getEndTime().toString());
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
            item.put("endTime", fmt(a.getEndTime()));
            item.put("endTimeRaw", a.getEndTime() == null ? null : a.getEndTime().toString());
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
