package com.example.farmerfinance.module.demand.service;

import com.example.farmerfinance.common.exception.BusinessException;
import com.example.farmerfinance.common.util.IdUtil;
import com.example.farmerfinance.module.demand.entity.Demand;
import com.example.farmerfinance.module.demand.mapper.DemandMapper;
import com.example.farmerfinance.module.user.entity.User;
import com.example.farmerfinance.module.user.mapper.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 需求业务：发布采购需求、需求大厅、我的需求、关闭 / 删除
 *
 * 需求是「以销定融」的入口，由投资方（采购方）发布求购意向，
 * 农户在大厅里看到后可以联系下单。
 */
@Service
public class DemandService {

    /** 与商品品类一致 */
    private static final Set<String> CATEGORIES = Set.of("粮食", "蔬菜", "水果", "禽畜", "水产");

    /** 需求数量单位，与前端 config/unit.js 的 UNITS 一致 */
    private static final Set<String> UNITS = Set.of("斤", "公斤", "个", "只", "尾", "棵", "把", "捆", "袋", "盒", "箱", "筐");

    /** 大厅一次返回上限，暂不分页，前端滚动浏览 */
    private static final int HALL_LIMIT = 100;

    /** 我的需求一次返回上限 */
    private static final int MY_LIMIT = 200;

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final DemandMapper demandMapper;
    private final UserMapper userMapper;

    public DemandService(DemandMapper demandMapper, UserMapper userMapper) {
        this.demandMapper = demandMapper;
        this.userMapper = userMapper;
    }

    /**
     * 发布需求
     *
     * @param body 前端表单：title / category / quantity / expectPrice / deadline / content
     */
    @Transactional
    public Map<String, Object> publish(String userId, Map<String, Object> body) {
        User publisher = requireUser(userId);
        if (body == null) {
            throw new BusinessException("请求参数不能为空");
        }

        Demand demand = buildDemand(body);
        demand.setId(IdUtil.next("D"));
        demand.setUserId(publisher.getId());
        demand.setStatus(0);
        demand.setAuditStatus(0);
        demand.setCreatedAt(LocalDateTime.now());

        demandMapper.insert(demand);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", demand.getId());
        data.put("title", demand.getTitle());
        data.put("statusText", "待审核");
        data.put("createdAt", demand.getCreatedAt().format(DT));
        return data;
    }

    /**
     * 编辑需求：发布人本人修改后重新提交，重新进入审核队列
     */
    @Transactional
    public Map<String, Object> update(String userId, String id, Map<String, Object> body) {
        User user = requireUser(userId);
        Demand exist = requireOwn(user.getId(), id);

        Demand demand = buildDemand(body);
        demand.setId(exist.getId());
        demand.setUserId(user.getId());

        int rows = demandMapper.update(demand);
        if (rows == 0) {
            throw new BusinessException("修改失败，请稍后重试");
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", demand.getId());
        data.put("title", demand.getTitle());
        data.put("statusText", "待审核");
        data.put("createdAt", exist.getCreatedAt() == null ? "" : exist.getCreatedAt().format(DT));
        return data;
    }

    /**
     * 从表单 body 解析并构建需求对象（含字段校验）
     */
    private Demand buildDemand(Map<String, Object> body) {
        if (body == null) {
            throw new BusinessException("请求参数不能为空");
        }

        String title = text(body.get("title"));
        if (title.length() < 2) {
            throw new BusinessException("需求标题至少 2 个字");
        }
        if (title.length() > 100) {
            throw new BusinessException("需求标题不超过 100 个字");
        }

        String category = text(body.get("category"));
        if (!CATEGORIES.contains(category)) {
            throw new BusinessException("请选择需求品类");
        }

        String unit = text(body.get("unit"));
        if (!UNITS.contains(unit)) {
            throw new BusinessException("请选择需求数量单位");
        }

        String content = text(body.get("content"));
        if (content.isEmpty()) {
            throw new BusinessException("请填写需求内容");
        }
        if (content.length() > 500) {
            throw new BusinessException("需求内容不超过 500 字");
        }

        BigDecimal quantity = parseQuantity(body.get("quantity"));
        BigDecimal expectPrice = parseExpectPrice(body.get("expectPrice"));
        LocalDate deadline = parseDeadline(body.get("deadline"));

        Demand demand = new Demand();
        demand.setTitle(title);
        demand.setCategory(category);
        demand.setContent(content);
        demand.setQuantity(quantity);
        demand.setUnit(unit);
        demand.setExpectPrice(expectPrice);
        demand.setDeadline(deadline);
        return demand;
    }

    /**
     * 需求大厅：所有登录用户都能看；已关闭的需求只有发布人本人和管理员能看到
     */
    public List<Map<String, Object>> listHall(String userId, String category, Integer status, String keyword) {
        User viewer = requireUser(userId);

        String cat = text(category);
        if (!cat.isEmpty() && !"全部".equals(cat) && !CATEGORIES.contains(cat)) {
            throw new BusinessException("品类不存在");
        }
        if (status != null && (status < 0 || status > 2)) {
            throw new BusinessException("状态不合法");
        }
        String kw = text(keyword);
        if (kw.length() > 30) {
            throw new BusinessException("搜索关键词最多 30 个字");
        }

        boolean isAdmin = "ADMIN".equals(viewer.getRole());
        List<Demand> list = demandMapper.selectHall(
                "全部".equals(cat) ? null : cat,
                status,
                kw.isEmpty() ? null : kw,
                viewer.getId(),
                isAdmin,
                HALL_LIMIT);

        List<Map<String, Object>> result = new ArrayList<>(list.size());
        for (Demand d : list) {
            result.add(toItem(d));
        }
        return result;
    }

    /**
     * 我的需求
     */
    public List<Map<String, Object>> listMine(String userId) {
        User user = requireUser(userId);
        List<Demand> list = demandMapper.selectByUserId(user.getId(), MY_LIMIT);

        List<Map<String, Object>> result = new ArrayList<>(list.size());
        for (Demand d : list) {
            result.add(toItem(d));
        }
        return result;
    }

    /**
     * 需求详情：只查单条
     */
    public Map<String, Object> detail(String userId, String id) {
        User viewer = requireUser(userId);
        if (id == null || id.isBlank()) {
            throw new BusinessException("需求不存在");
        }
        Demand d = demandMapper.selectById(id.trim());
        if (d == null) {
            throw new BusinessException("需求不存在或已删除");
        }

        boolean approved = d.getAuditStatus() != null && d.getAuditStatus() == 1;
        boolean privileged = viewer.getId().equals(d.getUserId()) || "ADMIN".equals(viewer.getRole());
        if (!approved && !privileged) {
            throw new BusinessException("该需求审核中或未通过");
        }
        // 已关闭的需求只有发布人本人和管理员能看到（大厅隐藏，详情也不允许直连访问）
        boolean closed = d.getStatus() != null && d.getStatus() == 2;
        if (closed && !privileged) {
            throw new BusinessException("该需求已关闭");
        }

        Map<String, Object> data = toItem(d);
        data.put("content", d.getContent() == null ? "" : d.getContent());
        data.put("publisherId", d.getUserId());
        data.put("publisherPhone", maskPhone(d.getPublisherPhone()));
        data.put("auditRemark", d.getAuditRemark() == null ? "" : d.getAuditRemark());
        return data;
    }

    /**
     * 关闭需求：发布人本人，待响应(0) / 已匹配(1) 都能关闭，已关闭(2) 不能再关
     */
    public void close(String userId, String id) {
        User user = requireUser(userId);
        Demand d = requireOwn(user.getId(), id);
        if (d.getStatus() != null && d.getStatus() == 2) {
            throw new BusinessException("该需求已关闭");
        }
        demandMapper.updateStatus(d.getId(), 2);
    }

    /**
     * 重新打开：已关闭(2) 的需求回到待响应(0)
     */
    public void reopen(String userId, String id) {
        User user = requireUser(userId);
        Demand d = requireOwn(user.getId(), id);
        if (d.getStatus() == null || d.getStatus() != 2) {
            throw new BusinessException("只有已关闭的需求才能重新打开");
        }
        demandMapper.updateStatus(d.getId(), 0);
    }

    /**
     * 标记已匹配：待响应(0) -> 已匹配(1)
     */
    public void match(String userId, String id) {
        User user = requireUser(userId);
        Demand d = requireOwn(user.getId(), id);
        if (d.getStatus() == null || d.getStatus() != 0) {
            throw new BusinessException("只有待响应的需求才能标记为已匹配");
        }
        demandMapper.updateStatus(d.getId(), 1);
    }

    /**
     * 取消匹配：已匹配(1) -> 待响应(0)
     */
    public void unmatch(String userId, String id) {
        User user = requireUser(userId);
        Demand d = requireOwn(user.getId(), id);
        if (d.getStatus() == null || d.getStatus() != 1) {
            throw new BusinessException("只有已匹配的需求才能取消匹配");
        }
        demandMapper.updateStatus(d.getId(), 0);
    }

    /**
     * 删除需求：只有发布人本人能删
     */
    public void remove(String userId, String id) {
        User user = requireUser(userId);
        Demand d = requireOwn(user.getId(), id);
        demandMapper.deleteById(d.getId());
    }

    /* ---------------- 校验与工具 ---------------- */

    private Demand requireOwn(String userId, String id) {
        if (id == null || id.isBlank()) {
            throw new BusinessException("需求不存在");
        }
        Demand d = demandMapper.selectById(id.trim());
        if (d == null) {
            throw new BusinessException("需求不存在或已删除");
        }
        if (!userId.equals(d.getUserId())) {
            throw new BusinessException("只能操作自己发布的需求");
        }
        return d;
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

    private Map<String, Object> toItem(Demand d) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", d.getId());
        item.put("title", d.getTitle());
        item.put("category", d.getCategory());
        item.put("quantity", d.getQuantity());
        item.put("unit", d.getUnit());
        item.put("expectPrice", d.getExpectPrice());
        item.put("deadline", d.getDeadline() == null ? "" : d.getDeadline().toString());
        item.put("status", d.getStatus());
        item.put("statusText", statusText(d.getStatus()));
        item.put("auditStatus", d.getAuditStatus());
        item.put("auditStatusText", auditStatusText(d.getAuditStatus()));
        item.put("auditRemark", d.getAuditRemark() == null ? "" : d.getAuditRemark());
        item.put("publisherName", d.getPublisherName() == null ? "平台用户" : d.getPublisherName());
        item.put("createdAt", d.getCreatedAt() == null ? "" : d.getCreatedAt().format(DT));
        return item;
    }

    private String auditStatusText(Integer auditStatus) {
        if (auditStatus == null) {
            return "待审核";
        }
        switch (auditStatus) {
            case 1:
                return "已通过";
            case 2:
                return "已驳回";
            default:
                return "待审核";
        }
    }

    private String statusText(Integer status) {
        if (status == null) {
            return "待响应";
        }
        switch (status) {
            case 1:
                return "已匹配";
            case 2:
                return "已关闭";
            default:
                return "待响应";
        }
    }

    private String text(Object raw) {
        return raw == null ? "" : String.valueOf(raw).trim();
    }

    private BigDecimal parseQuantity(Object raw) {
        String s = text(raw);
        if (s.isEmpty()) {
            throw new BusinessException("请填写需求数量");
        }
        BigDecimal value;
        try {
            value = new BigDecimal(s);
        } catch (NumberFormatException e) {
            throw new BusinessException("需求数量格式不正确");
        }
        if (value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("需求数量需大于 0");
        }
        if (value.compareTo(new BigDecimal("99999999")) > 0) {
            throw new BusinessException("需求数量超出范围");
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal parseExpectPrice(Object raw) {
        String s = text(raw);
        if (s.isEmpty()) {
            return null;
        }
        BigDecimal value;
        try {
            value = new BigDecimal(s);
        } catch (NumberFormatException e) {
            throw new BusinessException("期望单价格式不正确");
        }
        if (value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("期望单价需大于 0");
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private LocalDate parseDeadline(Object raw) {
        String s = text(raw);
        if (s.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(s);
        } catch (Exception e) {
            throw new BusinessException("交付日期格式不正确");
        }
    }

    private String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) {
            return "";
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }
}
