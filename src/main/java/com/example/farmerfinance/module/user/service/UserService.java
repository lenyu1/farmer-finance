package com.example.farmerfinance.module.user.service;

import com.example.farmerfinance.common.constant.UserRole;
import com.example.farmerfinance.common.exception.BusinessException;
import com.example.farmerfinance.common.util.IdUtil;
import com.example.farmerfinance.module.user.entity.User;
import com.example.farmerfinance.module.user.mapper.ProfileMapper;
import com.example.farmerfinance.module.user.mapper.UserMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户业务
 */
@Service
public class UserService {

    private final UserMapper userMapper;
    private final ProfileMapper profileMapper;

    public UserService(UserMapper userMapper, ProfileMapper profileMapper) {
        this.userMapper = userMapper;
        this.profileMapper = profileMapper;
    }

    /**
     * 登录校验，成功返回前端需要的用户信息（不含密码）
     */
    public Map<String, Object> login(String phone, String password) {
        if (phone == null || phone.trim().isEmpty()) {
            throw new BusinessException("请输入手机号");
        }
        if (password == null || password.isEmpty()) {
            throw new BusinessException("请输入密码");
        }

        String loginPhone = phone.trim();
        User user = userMapper.selectByPhone(loginPhone);

        // 账号不存在与密码错误使用同一提示，避免被用来试探手机号是否注册
        if (user == null || !password.equals(user.getPassword())) {
            throw new BusinessException("手机号或密码错误");
        }
        if (user.getStatus() != null && user.getStatus() == 0) {
            throw new BusinessException("该账号已被禁用，请联系平台管理员");
        }

        String name = user.getName();
        if (name == null || name.trim().isEmpty()) {
            name = "用户" + loginPhone.substring(Math.max(0, loginPhone.length() - 4));
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", user.getId());
        data.put("phone", user.getPhone());
        data.put("name", name);
        data.put("role", user.getRole());
        return data;
    }

    /**
     * 注册：五种身份里只开放农户、投资方、资金方、农业专家四种，
     * 管理员（ADMIN）由平台内部创建，不能自助注册
     * 成功返回与登录一致的用户信息，前端可直接进入首页
     */
    public Map<String, Object> register(String phone, String password, String name, String role) {
        String regPhone = phone == null ? "" : phone.trim();
        if (!regPhone.matches("^\\d{11}$")) {
            throw new BusinessException("手机号需为 11 位数字");
        }
        if (password == null || password.length() < 6 || password.length() > 20) {
            throw new BusinessException("密码长度需为 6-20 位");
        }

        String regRole = role == null ? "" : role.trim();
        if (!UserRole.canRegister(regRole)) {
            throw new BusinessException("请选择注册身份");
        }

        if (userMapper.selectByPhone(regPhone) != null) {
            throw new BusinessException("该手机号已注册，请直接登录");
        }

        String nick = name == null ? "" : name.trim();
        if (nick.isEmpty()) {
            nick = "用户" + regPhone.substring(7);
        }
        if (nick.length() > 15) {
            throw new BusinessException("昵称不能超过 15 个字");
        }

        User user = new User();
        user.setId(IdUtil.next("U"));
        user.setPhone(regPhone);
        user.setPassword(password);
        user.setName(nick);
        user.setRole(regRole);
        user.setStatus(1);

        try {
            userMapper.insert(user);
        } catch (DuplicateKeyException e) {
            // 并发注册同一手机号时，唯一索引 uk_user_phone 兜底
            throw new BusinessException("该手机号已注册，请直接登录");
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", user.getId());
        data.put("phone", user.getPhone());
        data.put("name", user.getName());
        data.put("role", user.getRole());
        return data;
    }

    /**
     * 个人主页。
     * <p>
     * 规则：普通身份的主页对外可见，手机号对非本人打码；
     * 管理员主页只对本人开放，别人访问一律 403 且不返回任何字段——
     * 前端据此显示统一的「该用户未开放个人主页」，不暴露账号是否存在。
     *
     * @param viewerId 当前登录人，可为空（未登录按他人处理）
     * @param targetId 被查看的人
     */
    public Map<String, Object> profile(String viewerId, String targetId) {
        String tid = text(targetId);
        if (tid.isEmpty()) {
            throw new BusinessException("缺少用户ID");
        }

        User target = userMapper.selectCard(tid);
        if (target == null) {
            throw new BusinessException(404, "用户不存在");
        }

        String vid = text(viewerId);
        boolean self = !vid.isEmpty() && vid.equals(target.getId());
        boolean admin = "ADMIN".equals(target.getRole());

        // 被禁用的账号与管理员一样，对外视为「未开放」
        if (target.getStatus() != null && target.getStatus() == 0) {
            throw new BusinessException(403, "该用户未开放个人主页");
        }
        if (admin && !self) {
            throw new BusinessException(403, "该用户未开放个人主页");
        }

        String name = text(target.getName());
        if (name.isEmpty()) {
            name = "用户" + target.getPhone().substring(Math.max(0, target.getPhone().length() - 4));
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", target.getId());
        data.put("name", name);
        data.put("avatar", name.substring(0, 1));
        data.put("role", target.getRole());
        data.put("intro", text(target.getIntro()));
        data.put("location", text(target.getLocation()));
        data.put("joinedAt", target.getCreatedAt() == null ? "" : target.getCreatedAt().toLocalDate().toString());
        data.put("joinedDays", joinedDays(target.getCreatedAt()));
        // 手机号只有本人能看到完整值
        data.put("phone", self ? target.getPhone() : maskPhone(target.getPhone()));
        data.put("phoneVisible", self);
        data.put("isSelf", self);
        data.put("privateAccount", admin);

        data.put("stats", buildStats(target, admin));
        data.put("products", admin ? List.of()
                : profileMapper.selectOnSaleProducts(target.getId(), 6));

        Map<String, Object> summary = safe(profileMapper.selectReviewSummary(target.getId()));
        Map<String, Object> review = new LinkedHashMap<>();
        review.put("avgScore", scoreValue(summary.get("avgScore")));
        review.put("count", intValue(summary.get("cnt")));
        review.put("items", admin ? List.of() : profileMapper.selectRecentReviews(target.getId(), 5));
        data.put("review", review);

        return data;
    }

    /**
     * 修改本人资料，只开放昵称、简介、地区三项
     */
    public Map<String, Object> updateProfile(String userId, Map<String, Object> body) {
        User me = requireUser(userId);
        if (body == null) {
            throw new BusinessException("请求参数不能为空");
        }

        String name = text(body.get("name"));
        if (name.isEmpty()) {
            throw new BusinessException("昵称不能为空");
        }
        if (name.length() > 15) {
            throw new BusinessException("昵称不能超过 15 个字");
        }

        String intro = text(body.get("intro"));
        if (intro.length() > 120) {
            throw new BusinessException("简介不能超过 120 个字");
        }

        String location = text(body.get("location"));
        if (location.length() > 50) {
            throw new BusinessException("所在地区不能超过 50 个字");
        }

        userMapper.updateProfile(me.getId(), name,
                intro.isEmpty() ? null : intro,
                location.isEmpty() ? null : location);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", me.getId());
        data.put("name", name);
        data.put("intro", intro);
        data.put("location", location);
        return data;
    }

    /**
     * 按身份组装主页上的四个数字
     */
    private List<Map<String, Object>> buildStats(User target, boolean admin) {
        List<Map<String, Object>> stats = new ArrayList<>(4);

        if (admin) {
            stats.add(stat("joinedDays", "加入平台", joinedDays(target.getCreatedAt()), "天"));
            stats.add(stat("role", "账号身份", "平台管理员", ""));
            return stats;
        }

        Map<String, Object> review = safe(profileMapper.selectReviewSummary(target.getId()));

        if ("FARMER".equals(target.getRole())) {
            Map<String, Object> sell = safe(profileMapper.selectSellStats(target.getId()));
            stats.add(stat("onSale", "在售货源", profileMapper.countOnSale(target.getId()), "种"));
            stats.add(stat("finishedCount", "已完成订单", intValue(sell.get("finishedCount")), "单"));
            stats.add(stat("finishedAmount", "累计成交额", moneyValue(sell.get("finishedAmount")), "元"));
            stats.add(stat("avgScore", "商品评分", scoreValue(review.get("avgScore")), "分"));
        } else if ("EXPERT".equals(target.getRole())) {
            Map<String, Object> article = safe(profileMapper.selectExpertArticleStats(target.getId()));
            stats.add(stat("articleCount", "发布文章", intValue(article.get("articleCount")), "篇"));
            stats.add(stat("viewSum", "阅读量", intValue(article.get("viewSum")), "次"));
        } else {
            Map<String, Object> buy = safe(profileMapper.selectBuyStats(target.getId()));
            stats.add(stat("buyCount", "采购订单", intValue(buy.get("buyCount")), "单"));
            stats.add(stat("buyAmount", "累计采购额", moneyValue(buy.get("buyAmount")), "元"));
            stats.add(stat("reviewCount", "收到评价", intValue(review.get("cnt")), "条"));
            stats.add(stat("avgScore", "平均评分", scoreValue(review.get("avgScore")), "分"));
        }
        return stats;
    }

    private Map<String, Object> stat(String key, String label, Object value, String unit) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("key", key);
        m.put("label", label);
        m.put("value", value);
        m.put("unit", unit);
        return m;
    }

    private User requireUser(String userId) {
        String id = text(userId);
        User user = id.isEmpty() ? null : userMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(401, "登录已失效，请重新登录");
        }
        return user;
    }

    private String text(Object raw) {
        return raw == null ? "" : String.valueOf(raw).trim();
    }

    private Map<String, Object> safe(Map<String, Object> raw) {
        return raw == null ? Map.of() : raw;
    }

    /**
     * 统计查询返回的数值类型随驱动可能是 Long / Integer / BigDecimal，统一收口
     */
    private int intValue(Object raw) {
        if (raw instanceof Number n) {
            return n.intValue();
        }
        return 0;
    }

    private double moneyValue(Object raw) {
        if (raw instanceof BigDecimal b) {
            return b.setScale(2, java.math.RoundingMode.HALF_UP).doubleValue();
        }
        if (raw instanceof Number n) {
            return n.doubleValue();
        }
        return 0D;
    }

    private double scoreValue(Object raw) {
        if (raw instanceof Number n) {
            return Math.round(n.doubleValue() * 10) / 10D;
        }
        return 0D;
    }

    private int joinedDays(java.time.LocalDateTime createdAt) {
        if (createdAt == null) {
            return 0;
        }
        long days = ChronoUnit.DAYS.between(createdAt.toLocalDate(), LocalDate.now());
        return (int) Math.max(1, days);
    }

    /**
     * 手机号打码：13900000202 → 139****0202
     */
    private String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) {
            return "";
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }
}
