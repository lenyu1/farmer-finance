package com.example.farmerfinance.module.user.service;

import com.example.farmerfinance.common.constant.UserRole;
import com.example.farmerfinance.common.exception.BusinessException;
import com.example.farmerfinance.common.util.IdUtil;
import com.example.farmerfinance.module.user.entity.User;
import com.example.farmerfinance.module.user.mapper.AdminLogMapper;
import com.example.farmerfinance.module.user.mapper.ProfileMapper;
import com.example.farmerfinance.module.user.mapper.UserMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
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
    private final AdminLogMapper adminLogMapper;

    public UserService(UserMapper userMapper, ProfileMapper profileMapper, AdminLogMapper adminLogMapper) {
        this.userMapper = userMapper;
        this.profileMapper = profileMapper;
        this.adminLogMapper = adminLogMapper;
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

        data.put("stats", buildStats(target, self));

        // 各角色主页的左栏内容不同，统一放进 panel，前端按 role 渲染
        switch (text(target.getRole())) {
            case "FARMER" -> buildFarmerPanel(data, target, self);
            case "INVESTOR" -> buildInvestorPanel(data, target, self);
            case "FUNDER" -> buildFunderPanel(data, target, self);
            case "EXPERT" -> buildExpertPanel(data, target, self);
            default -> buildAdminPanel(data, target);
        }

        // 访客能不能在这个主页写评价（只有农户能评价投资方/资金方/专家，每天 2 条）
        data.put("commentAbility", commentAbility(vid, target, self));

        return data;
    }

    // ==================================================================
    // 各角色主页内容
    // ==================================================================

    /**
     * 农户：货源 + 商品评价；本人额外给待办
     */
    private void buildFarmerPanel(Map<String, Object> data, User target, boolean self) {
        data.put("products", profileMapper.selectOnSaleProducts(target.getId(), 6));
        data.put("review", productReview(target.getId()));
        if (self) {
            data.put("todo", List.of(
                    todo("待发货", profileMapper.countSellerToShip(target.getId()), "买家已付款，等你发货"),
                    todo("未读消息", profileMapper.countUnreadMessage(target.getId()), "买家咨询与平台通知")
            ));
        }
    }

    /**
     * 投资方：采购需求 + 主页评价；本人额外给待办
     */
    private void buildInvestorPanel(Map<String, Object> data, User target, boolean self) {
        Map<String, Object> demand = safe(profileMapper.selectDemandStats(target.getId()));
        data.put("demands", profileMapper.selectDemands(target.getId(), self ? 6 : 8));
        data.put("demandStats", demand);
        data.put("review", profileReview(target.getId()));
        if (self) {
            data.put("todo", List.of(
                    todo("待收货", profileMapper.countBuyerToReceive(target.getId()), "已发货，等待你确认收货"),
                    todo("进行中需求", intValue(demand.get("active")), "还在等农户响应"),
                    todo("未读消息", profileMapper.countUnreadMessage(target.getId()), "农户报价与平台通知")
            ));
        }
    }

    /**
     * 资金方：待审队列 + 经营指标 + 主页评价；本人额外给待办
     */
    private void buildFunderPanel(Map<String, Object> data, User target, boolean self) {
        Map<String, Object> funder = safe(profileMapper.selectFunderStats(target.getId()));
        data.put("funder", funder);
        if (self) {
            data.put("financeQueue", profileMapper.selectPendingFinance(target.getId(), 6));
            data.put("todo", List.of(
                    todo("待审申请", intValue(funder.get("pending")), "农户提交的融资申请"),
                    todo("待放款", intValue(funder.get("waitingLend")), "已通过审核，尚未放款"),
                    todo("逾期记录", intValue(funder.get("overdueCount")), "需要跟进催收")
            ));
        }
        data.put("review", profileReview(target.getId()));
    }

    /**
     * 专家：预约日程或文章 + 主页评价；本人额外给待办
     */
    private void buildExpertPanel(Map<String, Object> data, User target, boolean self) {
        LocalDate today = LocalDate.now();
        LocalDateTime weekStart = today.with(java.time.DayOfWeek.MONDAY).atStartOfDay();
        LocalDateTime weekEnd = weekStart.plusDays(7);
        Map<String, Object> appoint = safe(profileMapper.selectExpertAppointStats(
                target.getId(), weekStart, weekEnd));

        data.put("appointStats", appoint);
        data.put("review", profileReview(target.getId()));

        if (self) {
            data.put("appoints", profileMapper.selectExpertAppoints(
                    target.getId(), today.minusDays(1).atStartOfDay(), 6));
            data.put("todo", List.of(
                    todo("待确认预约", intValue(appoint.get("pending")), "农户约了时间，等你确认"),
                    todo("未读消息", profileMapper.countUnreadMessage(target.getId()), "预约沟通与咨询")
            ));
        } else {
            data.put("articles", profileMapper.selectExpertArticles(target.getId(), 6));
        }
    }

    /**
     * 管理员：待办构成 + 最近管理动作 + 用户构成（主页只对自己可见）
     */
    private void buildAdminPanel(Map<String, Object> data, User target) {
        data.put("admin", adminPendingStats());
        data.put("adminLogs", adminLogMapper.selectRecent(50));
    }

    /**
     * 管理员的待审口径：商品、需求、文章
     */
    private Map<String, Object> adminPendingStats() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("pendingProduct", profileMapper.countPendingProduct());
        m.put("pendingDemand", profileMapper.countPendingDemand());
        m.put("pendingArticle", profileMapper.countPendingKnowledge());
        m.put("totalUser", profileMapper.countAllUsers());
        m.put("roles", profileMapper.selectRoleCounts());
        return m;
    }

    /**
     * 商品评价（农户主页）
     */
    private Map<String, Object> productReview(String userId) {
        Map<String, Object> summary = safe(profileMapper.selectReviewSummary(userId));
        Map<String, Object> review = new LinkedHashMap<>();
        review.put("avgScore", scoreValue(summary.get("avgScore")));
        review.put("count", intValue(summary.get("cnt")));
        review.put("items", profileMapper.selectRecentReviews(userId, 5));
        review.put("source", "PRODUCT");
        return review;
    }

    /**
     * 主页评价（投资方 / 资金方 / 专家）
     */
    private Map<String, Object> profileReview(String userId) {
        Map<String, Object> summary = safe(profileMapper.selectProfileReviewSummary(userId));
        Map<String, Object> review = new LinkedHashMap<>();
        review.put("avgScore", scoreValue(summary.get("avgScore")));
        review.put("count", intValue(summary.get("cnt")));
        review.put("items", profileMapper.selectProfileReviews(userId, 6));
        review.put("source", "USER");
        return review;
    }

    /**
     * 评价权限：只有农户能评价投资方/资金方/专家，且不能评价自己，每天 2 条
     */
    private Map<String, Object> commentAbility(String viewerId, User target, boolean self) {
        Map<String, Object> ability = new LinkedHashMap<>();
        int limit = 2;
        boolean canWrite = false;
        String reason = "";

        String targetRole = text(target.getRole());
        boolean roleOpen = "INVESTOR".equals(targetRole)
                || "FUNDER".equals(targetRole)
                || "EXPERT".equals(targetRole);

        if (self) {
            reason = "自己不能评价自己";
        } else if (viewerId.isEmpty()) {
            reason = "登录后可以评价";
        } else if (!roleOpen) {
            reason = "农户主页的评价来自成交订单";
        } else {
            User viewer = userMapper.selectById(viewerId);
            if (viewer == null) {
                reason = "登录后可以评价";
            } else if (!"FARMER".equals(text(viewer.getRole()))) {
                reason = "只有农户可以评价";
            } else {
                canWrite = true;
            }
        }

        int used = canWrite
                ? profileMapper.countTodayProfileComment(viewerId, target.getId())
                : 0;

        ability.put("canWrite", canWrite && used < limit);
        ability.put("remaining", Math.max(0, limit - used));
        ability.put("limit", limit);
        ability.put("reason", canWrite ? "" : reason);
        return ability;
    }

    /**
     * 写一条主页评价：农户 → 投资方/资金方/专家，每人每天最多 2 条
     */
    public Map<String, Object> writeComment(String userId, String targetId, Map<String, Object> body) {
        User me = requireUser(userId);
        if (!"FARMER".equals(text(me.getRole()))) {
            throw new BusinessException(403, "只有农户可以评价");
        }

        User target = userMapper.selectCard(text(targetId));
        if (target == null) {
            throw new BusinessException(404, "用户不存在");
        }
        if (me.getId().equals(target.getId())) {
            throw new BusinessException("不能评价自己");
        }
        String targetRole = text(target.getRole());
        if (!"INVESTOR".equals(targetRole) && !"FUNDER".equals(targetRole) && !"EXPERT".equals(targetRole)) {
            throw new BusinessException("该用户不支持主页评价");
        }

        String content = body == null ? "" : text(body.get("content"));
        if (content.isEmpty()) {
            throw new BusinessException("评价内容不能为空");
        }
        if (content.length() > 200) {
            throw new BusinessException("评价不能超过 200 个字");
        }

        Integer score = null;
        Object rawScore = body.get("score");
        if (rawScore instanceof Number n) {
            score = Math.max(1, Math.min(5, n.intValue()));
        }

        int used = profileMapper.countTodayProfileComment(me.getId(), target.getId());
        if (used >= 2) {
            throw new BusinessException("今天对 TA 的评价次数已用完，明天再来");
        }

        String id = IdUtil.next("M");
        profileMapper.insertProfileComment(id, me.getId(), target.getId(), content, score);
        return profileReview(target.getId());
    }

    /**
     * 管理员删除主页评价：软删除，保留删除人与时间
     */
    public void deleteComment(String userId, String commentId) {
        User me = requireUser(userId);
        if (!"ADMIN".equals(text(me.getRole()))) {
            throw new BusinessException(403, "只有管理员可以删除评价");
        }

        Map<String, Object> comment = profileMapper.selectCommentById(text(commentId));
        if (comment == null) {
            throw new BusinessException(404, "评价不存在");
        }
        if (!"USER".equals(text(comment.get("targetType")))) {
            throw new BusinessException("只能删除主页评价");
        }
        if (intValue(comment.get("status")) == 0) {
            throw new BusinessException("这条评价已经删除");
        }

        profileMapper.softDeleteComment(text(commentId), me.getId());
        adminLogMapper.insert(IdUtil.next("AL"), me.getId(), "删除评价", "comment",
                text(commentId), text(comment.get("content")), "管理员在个人主页删除");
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
    private List<Map<String, Object>> buildStats(User target, boolean self) {
        List<Map<String, Object>> stats = new ArrayList<>(4);
        String role = text(target.getRole());

        // 管理员：先看待办总量，再看分项与平台规模
        if ("ADMIN".equals(role)) {
            Map<String, Object> a = adminPendingStats();
            int pp = intValue(a.get("pendingProduct"));
            int pd = intValue(a.get("pendingDemand"));
            int pa = intValue(a.get("pendingArticle"));
            stats.add(stat("todo", "待办", pp + pd + pa, "项",
                    "商品 " + pp + " · 需求 " + pd + " · 文章 " + pa));
            stats.add(stat("pendingProduct", "待审商品", pp, "件"));
            stats.add(stat("pendingDemand", "待审需求", pd, "条"));
            stats.add(stat("totalUser", "平台用户", intValue(a.get("totalUser")), "人"));
            return stats;
        }

        if ("FARMER".equals(role)) {
            Map<String, Object> sell = safe(profileMapper.selectSellStats(target.getId()));
            Map<String, Object> review = safe(profileMapper.selectReviewSummary(target.getId()));
            stats.add(stat("onSale", "在售货源", profileMapper.countOnSale(target.getId()), "种"));
            if (self) {
                stats.add(stat("toShip", "待发货", profileMapper.countSellerToShip(target.getId()), "单"));
            } else {
                stats.add(stat("finishedCount", "已完成订单", intValue(sell.get("finishedCount")), "单"));
            }
            stats.add(stat("finishedAmount", "累计成交额", moneyValue(sell.get("finishedAmount")), "元"));
            stats.add(stat("avgScore", "商品评分", scoreValue(review.get("avgScore")), "分"));
            return stats;
        }

        if ("INVESTOR".equals(role)) {
            Map<String, Object> demand = safe(profileMapper.selectDemandStats(target.getId()));
            Map<String, Object> buy = safe(profileMapper.selectBuyStats(target.getId()));
            if (self) {
                stats.add(stat("activeDemand", "进行中需求", intValue(demand.get("active")), "条"));
                stats.add(stat("toReceive", "待收货", profileMapper.countBuyerToReceive(target.getId()), "单"));
            } else {
                stats.add(stat("publishedDemand", "已发布需求", intValue(demand.get("total")), "条"));
                stats.add(stat("finishedOrder", "已完成订单", intValue(buy.get("finishedCount")), "单"));
            }
            stats.add(stat("buyAmount", "累计采购额", moneyValue(buy.get("buyAmount")), "元"));
            return stats;
        }

        if ("FUNDER".equals(role)) {
            Map<String, Object> f = safe(profileMapper.selectFunderStats(target.getId()));
            if (self) {
                stats.add(stat("pending", "待审申请", intValue(f.get("pending")), "笔"));
                stats.add(stat("yearLent", "本年放款", tenThousand(f.get("yearLent")), "万元"));
                stats.add(stat("outstanding", "在贷余额", tenThousand(f.get("outstanding")), "万元"));
                stats.add(stat("overdue", "逾期率", overdueRate(f), "%",
                        "逾期 " + intValue(f.get("overdueCount")) + " 笔"));
            } else {
                stats.add(stat("servedFarmers", "已服务农户", intValue(f.get("servedFarmers")), "户"));
                stats.add(stat("yearLent", "本年放款", tenThousand(f.get("yearLent")), "万元"));
                stats.add(stat("avgDays", "平均放款时效", numberValue(f.get("avgDays")), "天"));
                stats.add(stat("passRate", "综合通过率", passRate(f), "%"));
            }
            return stats;
        }

        // 专家
        Map<String, Object> article = safe(profileMapper.selectExpertArticleStats(target.getId()));
        Map<String, Object> review = safe(profileMapper.selectProfileReviewSummary(target.getId()));
        LocalDate today = LocalDate.now();
        LocalDateTime weekStart = today.with(java.time.DayOfWeek.MONDAY).atStartOfDay();
        Map<String, Object> appoint = safe(profileMapper.selectExpertAppointStats(
                target.getId(), weekStart, weekStart.plusDays(7)));
        if (self) {
            stats.add(stat("pendingAppoint", "待确认预约", intValue(appoint.get("pending")), "个"));
            stats.add(stat("weekAppoint", "本周已排", intValue(appoint.get("weekCount")), "个"));
            stats.add(stat("doneAppoint", "累计咨询", intValue(appoint.get("done")), "次"));
        } else {
            stats.add(stat("articleCount", "技术文章", intValue(article.get("articleCount")), "篇"));
            stats.add(stat("viewSum", "文章阅读", intValue(article.get("viewSum")), "次"));
            stats.add(stat("doneAppoint", "累计咨询", intValue(appoint.get("done")), "次"));
        }
        stats.add(stat("avgScore", "咨询评分", scoreValue(review.get("avgScore")), "分"));
        return stats;
    }

    private Map<String, Object> stat(String key, String label, Object value, String unit) {
        return stat(key, label, value, unit, "");
    }

    private Map<String, Object> stat(String key, String label, Object value, String unit, String sub) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("key", key);
        m.put("label", label);
        m.put("value", value);
        m.put("unit", unit);
        m.put("sub", sub == null ? "" : sub);
        return m;
    }

    private Map<String, Object> todo(String label, int count, String hint) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("label", label);
        m.put("count", count);
        m.put("hint", hint);
        return m;
    }

    /** 元 → 万元，保留一位小数 */
    private double tenThousand(Object raw) {
        return Math.round(moneyValue(raw) / 1000D) / 10D;
    }

    /** 逾期率：逾期笔数 / 总放款笔数 */
    private double overdueRate(Map<String, Object> f) {
        int total = intValue(f.get("recordCount"));
        if (total <= 0) {
            return 0D;
        }
        return Math.round(intValue(f.get("overdueCount")) * 1000D / total) / 10D;
    }

    /** 通过率：通过（含已放款/已还清）/（通过 + 驳回） */
    private double passRate(Map<String, Object> f) {
        int passed = intValue(f.get("passed"));
        int rejected = intValue(f.get("rejected"));
        int total = passed + rejected;
        if (total <= 0) {
            return 0D;
        }
        return Math.round(passed * 1000D / total) / 10D;
    }

    private double numberValue(Object raw) {
        if (raw instanceof Number n) {
            return Math.round(n.doubleValue() * 10) / 10D;
        }
        return 0D;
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
