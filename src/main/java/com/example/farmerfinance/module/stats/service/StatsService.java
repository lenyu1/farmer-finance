package com.example.farmerfinance.module.stats.service;

import com.example.farmerfinance.common.constant.UserRole;
import com.example.farmerfinance.common.exception.BusinessException;
import com.example.farmerfinance.module.stats.mapper.StatsMapper;
import com.example.farmerfinance.module.user.entity.User;
import com.example.farmerfinance.module.user.mapper.UserMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 数据看板业务：按当前登录角色返回对应的经营/运营指标。
 *
 * 接口统一走 GET /api/stats/dashboard，服务端根据 X-User-Id 查库确定角色，
 * 不信任前端传的身份。五种角色看不同内容：
 *   农户 → 经营概况；投资方 → 采购概况；资金方 → 放款概况；
 *   专家 → 知识概况（复用平台数据 + 自身文章）；管理员 → 平台总览。
 */
@Service
public class StatsService {

    /** 趋势图默认统计天数 */
    private static final int TREND_DAYS = 30;

    /** 库存预警阈值：低于等于此值即视为库存紧张 */
    private static final int LOW_STOCK_THRESHOLD = 50;

    /** 排行条数 */
    private static final int RANK_LIMIT = 5;

    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("MM-dd");

    /** 系统数据允许下钻的身份白名单，避免前端传入任意值 */
    private static final Set<String> ROLE_CODES = Set.of(
            UserRole.FARMER, UserRole.INVESTOR, UserRole.FUNDER, UserRole.EXPERT, UserRole.ADMIN);

    private static final Map<String, String> ROLE_NAMES = Map.of(
            UserRole.FARMER, "农户",
            UserRole.INVESTOR, "投资方",
            UserRole.FUNDER, "资金方",
            UserRole.EXPERT, "农业专家",
            UserRole.ADMIN, "管理员");

    private final StatsMapper statsMapper;
    private final UserMapper userMapper;

    public StatsService(StatsMapper statsMapper, UserMapper userMapper) {
        this.statsMapper = statsMapper;
        this.userMapper = userMapper;
    }

    /**
     * 数据看板总入口。
     *
     * @param days 趋势统计天数，1~90，默认 30
     * @param type 视角：sale 销售、purchase 进货、system 管理员的系统数据
     * @param role 系统数据的身份下钻，仅管理员 + system 生效
     */
    public Map<String, Object> dashboard(String userId, Integer days, String type, String role) {
        User user = requireUser(userId);

        int span = days == null ? TREND_DAYS : days;
        if (span < 1) {
            span = 1;
        } else if (span > 90) {
            span = 90;
        }

        // 买卖方向：purchase = 进货（按 buyer_id），其余一律 sale = 销售（按 seller_id）
        String direction = "purchase".equalsIgnoreCase(type) ? "purchase" : "sale";
        // 管理员「系统数据」视角：平台实时数据，可按身份下钻；current 为旧称，兼容保留
        boolean system = UserRole.ADMIN.equals(user.getRole())
                && ("system".equalsIgnoreCase(type) || "current".equalsIgnoreCase(type));

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("role", user.getRole());
        data.put("userName", user.getName() == null || user.getName().isEmpty()
                ? user.getPhone() : user.getName());
        data.put("days", span);
        data.put("type", system ? "system" : direction);

        LocalDateTime start = LocalDate.now().minusDays(span - 1L).atStartOfDay();

        switch (user.getRole()) {
            case UserRole.ADMIN:
                if (system) {
                    // 系统数据：全平台实时快照，或按身份下钻后的该角色数据
                    data.putAll(systemData(role));
                } else {
                    // 收入 / 支出：只统计管理员本人，口径与其他角色完全一致
                    data.put("overview", dealOverview(direction, user.getId()));
                    data.put("trend", buildTrend(statsMapper.salesTrend(start, direction, user.getId()), span, true));
                    data.put("category", statsMapper.categorySales(direction, user.getId()));
                    data.put("rank", statsMapper.productRank(direction, user.getId(), RANK_LIMIT));
                    data.put("lowStock", statsMapper.lowStock(user.getId(), LOW_STOCK_THRESHOLD));
                    data.put("todo", new ArrayList<Map<String, Object>>());
                    data.put("financeStatus", financeStatus("FARMER", user.getId()));
                }
                break;

            case UserRole.FUNDER:
                data.put("overview", dealOverview(direction, user.getId()));
                data.put("trend", buildTrend(statsMapper.salesTrend(start, direction, user.getId()), span, true));
                data.put("category", statsMapper.categorySales(direction, user.getId()));
                data.put("rank", statsMapper.productRank(direction, user.getId(), RANK_LIMIT));
                data.put("todo", funderTodo());
                data.put("financeStatus", financeStatus("FUNDER", null));
                break;

            case UserRole.INVESTOR:
                data.put("overview", dealOverview(direction, user.getId()));
                data.put("trend", buildTrend(statsMapper.salesTrend(start, direction, user.getId()), span, true));
                data.put("category", statsMapper.categorySales(direction, user.getId()));
                data.put("rank", statsMapper.productRank(direction, user.getId(), RANK_LIMIT));
                data.put("todo", new ArrayList<Map<String, Object>>());
                data.put("financeStatus", new ArrayList<Map<String, Object>>());
                break;

            case UserRole.EXPERT:
                data.put("overview", dealOverview(direction, user.getId()));
                data.put("trend", buildTrend(statsMapper.salesTrend(start, direction, user.getId()), span, true));
                data.put("category", statsMapper.categorySales(direction, user.getId()));
                data.put("rank", statsMapper.productRank(direction, user.getId(), RANK_LIMIT));
                data.put("todo", new ArrayList<Map<String, Object>>());
                data.put("financeStatus", new ArrayList<Map<String, Object>>());
                break;

            case UserRole.FARMER:
            default:
                data.put("overview", dealOverview(direction, user.getId()));
                data.put("trend", buildTrend(statsMapper.salesTrend(start, direction, user.getId()), span, true));
                data.put("category", statsMapper.categorySales(direction, user.getId()));
                data.put("rank", statsMapper.productRank(direction, user.getId(), RANK_LIMIT));
                data.put("todo", new ArrayList<Map<String, Object>>());
                data.put("financeStatus", financeStatus("FARMER", user.getId()));
                data.put("lowStock", statsMapper.lowStock(user.getId(), LOW_STOCK_THRESHOLD));
                break;
        }

        return data;
    }

    /* ---------------- 各角色概览装配 ---------------- */

    /** 管理员：平台总览 KPI */
    private Map<String, Object> adminOverview() {
        Map<String, Object> row = statsMapper.platformOverview();
        Map<String, Object> todo = statsMapper.adminTodo();
        Map<String, Object> overview = new LinkedHashMap<>();
        overview.put("totalUser", num(row, "totalUser"));
        overview.put("onlineProduct", num(row, "onlineProduct"));
        overview.put("totalOrder", num(row, "totalOrder"));
        overview.put("totalAmount", num(row, "totalAmount"));
        overview.put("totalLoan", num(row, "totalLoan"));
        overview.put("pendingProduct", num(todo, "pendingProduct"));
        overview.put("pendingDemand", num(todo, "pendingDemand"));
        overview.put("pendingFinance", num(todo, "pendingFinance"));
        return overview;
    }

    /** 农户：经营 KPI */
    private Map<String, Object> farmerOverview(String userId) {
        Map<String, Object> row = statsMapper.farmerOverview(userId);
        Map<String, Object> overview = new LinkedHashMap<>();
        overview.put("totalSales", num(row, "totalSales"));
        overview.put("totalAmount", num(row, "totalAmount"));
        overview.put("onlineProduct", num(row, "onlineProduct"));
        overview.put("pendingShip", num(row, "pendingShip"));
        overview.put("totalView", num(row, "totalView"));
        return overview;
    }

    /** 交易概览：销售/进货通用 KPI（金额、订单数、件数、待处理数） */
    private Map<String, Object> dealOverview(String direction, String userId) {
        Map<String, Object> row = statsMapper.dealOverview(direction, userId);
        Map<String, Object> overview = new LinkedHashMap<>();
        overview.put("totalAmount", num(row, "totalAmount"));
        overview.put("totalOrder", num(row, "totalOrder"));
        overview.put("totalCount", num(row, "totalCount"));
        overview.put("pendingCount", num(row, "pendingCount"));
        return overview;
    }

    /** 投资方：采购 KPI */
    private Map<String, Object> investorOverview(String userId) {
        Map<String, Object> row = statsMapper.investorOverview(userId);
        Map<String, Object> overview = new LinkedHashMap<>();
        overview.put("totalAmount", num(row, "totalAmount"));
        overview.put("totalOrder", num(row, "totalOrder"));
        overview.put("totalDemand", num(row, "totalDemand"));
        overview.put("pendingReceive", num(row, "pendingReceive"));
        return overview;
    }

    /** 资金方：放款 KPI */
    private Map<String, Object> funderOverview(String userId) {
        Map<String, Object> row = statsMapper.funderOverview(userId);
        Map<String, Object> overview = new LinkedHashMap<>();
        overview.put("totalLoan", num(row, "totalLoan"));
        overview.put("loanCount", num(row, "loanCount"));
        overview.put("pendingApply", num(row, "pendingApply"));
        overview.put("totalRepay", num(row, "totalRepay"));
        return overview;
    }

    /** 专家：知识概况 KPI（文章数、总阅读、待处理预约） */
    private Map<String, Object> expertOverview(String userId) {
        Map<String, Object> row = statsMapper.expertOverview(userId);
        Map<String, Object> overview = new LinkedHashMap<>();
        overview.put("articleCount", num(row, "articleCount"));
        overview.put("totalView", num(row, "totalView"));
        overview.put("pendingAppoint", num(row, "pendingAppoint"));
        return overview;
    }

    /** 管理员待办 */
    private List<Map<String, Object>> adminTodo() {
        Map<String, Object> todo = statsMapper.adminTodo();
        List<Map<String, Object>> list = new ArrayList<>();
        list.add(todoItem("待审核商品", num(todo, "pendingProduct"), "/admin/products"));
        list.add(todoItem("待审核需求", num(todo, "pendingDemand"), "/admin/demands"));
        list.add(todoItem("待审核融资", num(todo, "pendingFinance"), "/finance/audit"));
        return list;
    }

    /** 资金方待办 */
    private List<Map<String, Object>> funderTodo() {
        Map<String, Object> todo = statsMapper.adminTodo();
        List<Map<String, Object>> list = new ArrayList<>();
        list.add(todoItem("待审核融资申请", num(todo, "pendingFinance"), "/finance/audit"));
        return list;
    }

    private Map<String, Object> todoItem(String label, long count, String path) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("label", label);
        item.put("count", count);
        item.put("path", path);
        return item;
    }

    /** 角色占比 */
    private List<Map<String, Object>> roleDist() {
        List<Map<String, Object>> result = new ArrayList<>();
        Map<String, String> names = Map.of(
                UserRole.FARMER, "农户",
                UserRole.INVESTOR, "投资方",
                UserRole.FUNDER, "资金方",
                UserRole.EXPERT, "农业专家",
                UserRole.ADMIN, "管理员"
        );
        for (Map<String, Object> row : statsMapper.roleDistribution()) {
            Object role = row.get("role");
            Object cnt = row.get("cnt");
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", names.getOrDefault(String.valueOf(role), String.valueOf(role)));
            item.put("role", String.valueOf(role));
            item.put("value", cnt == null ? 0 : ((Number) cnt).intValue());
            result.add(item);
        }
        return result;
    }

    /** 融资状态分布 */
    private List<Map<String, Object>> financeStatus(String role, String userId) {
        List<Map<String, Object>> result = new ArrayList<>();
        Map<Integer, String> names = Map.of(
                0, "待审核",
                1, "审核通过",
                2, "审核驳回",
                3, "已放款",
                4, "已还清"
        );
        for (Map<String, Object> row : statsMapper.financeStatus(role, userId)) {
            Object status = row.get("status");
            Object cnt = row.get("cnt");
            Object amount = row.get("amount");
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", names.getOrDefault(status == null ? -1 : ((Number) status).intValue(), "未知"));
            item.put("value", cnt == null ? 0 : ((Number) cnt).intValue());
            item.put("amount", amount == null ? 0 : ((Number) amount).doubleValue());
            result.add(item);
        }
        return result;
    }

    /**
     * 管理员「系统数据」视图的实时快照：当前各状态订单数。
     * 与趋势图不同，这里统计的是库中此刻的订单，不套用 days 时间窗口；
     * 传入角色时只统计买卖任一方属于该身份的订单；
     * 没有订单的状态补 0，保证前端柱状图始终有 5 根柱。
     */
    private Map<String, Object> currentSnapshot(String role) {
        Map<Integer, String> names = Map.of(
                0, "待付款",
                1, "待发货",
                2, "待收货",
                3, "已完成",
                4, "已取消"
        );
        List<Map<String, Object>> rows = (role == null || role.isEmpty())
                ? statsMapper.orderStatusDist()
                : statsMapper.roleOrderStatusDist(role);
        Map<Integer, Integer> counts = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            Object status = row.get("status");
            Object cnt = row.get("cnt");
            counts.put(status == null ? -1 : ((Number) status).intValue(),
                    cnt == null ? 0 : ((Number) cnt).intValue());
        }
        List<Map<String, Object>> orderStatus = new ArrayList<>();
        for (int i = 0; i <= 4; i++) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", names.get(i));
            item.put("value", counts.getOrDefault(i, 0));
            orderStatus.add(item);
        }
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("orderStatus", orderStatus);
        return snapshot;
    }

    /* ---------------- 管理员「系统数据」 ---------------- */

    /**
     * 系统数据：全平台视角，或按身份下钻后的单一角色视角。
     * 卡片标签与数值由服务端装配，前端直接渲染，保证切换身份时文案与口径一致。
     */
    private Map<String, Object> systemData(String role) {
        String code = role == null ? "" : role.trim().toUpperCase();
        if (!ROLE_CODES.contains(code)) {
            code = "";
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("roleDist", roleDist());     // 始终返回全量角色分布，供饼图点击下钻
        out.put("roleFilter", code);

        if (code.isEmpty()) {
            Map<String, Object> o = adminOverview();
            out.put("scope", scopeCard("全部", "", "全平台实时数据 · 点击右侧身份可下钻查看该角色数据"));
            out.put("kpis", List.of(
                    card("注册用户", o.get("totalUser"), "", "平台累计账号"),
                    card("在售商品", o.get("onlineProduct"), "", "审核通过且上架"),
                    card("累计订单", o.get("totalOrder"), "", "全部交易订单"),
                    card("待审商品", o.get("pendingProduct"), "", "等待平台处理")));
            out.put("details", List.of(
                    card("累计成交额", o.get("totalAmount"), "¥", "已付款且未取消"),
                    card("累计放款额", o.get("totalLoan"), "¥", "放款记录合计"),
                    card("待审需求", o.get("pendingDemand"), "", "采购需求"),
                    card("待审融资", o.get("pendingFinance"), "", "融资申请")));
            out.put("chartTitle", "当前订单状态分布");
            out.put("rankTitle", "热销货源 TOP5");
            out.put("snapshot", currentSnapshot(null));
            out.put("rank", statsMapper.productRank("all", null, RANK_LIMIT));
            out.put("financeStatus", financeStatus("ADMIN", null));
            out.put("todo", adminTodo());
            return out;
        }

        String name = ROLE_NAMES.getOrDefault(code, code);
        Map<String, Object> s = statsMapper.roleSummary(code);
        long userCount = num(s, "userCount");
        out.put("scope", scopeCard(name, code,
                "共 " + userCount + " 位" + name + " · 以下数据按该身份的交易与业务汇总"));
        out.put("kpis", roleKpis(name, code, s));
        out.put("details", roleDetails(code, s));
        out.put("chartTitle", name + "订单状态分布");
        out.put("rankTitle", name + "热销货源 TOP5");
        out.put("snapshot", currentSnapshot(code));
        out.put("rank", statsMapper.roleProductRank(code, RANK_LIMIT));
        out.put("financeStatus", roleFinanceStatus(code));
        out.put("todo", new ArrayList<Map<String, Object>>());
        return out;
    }

    private Map<String, Object> scopeCard(String name, String role, String note) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", name);
        m.put("role", role);
        m.put("note", note);
        return m;
    }

    private Map<String, Object> card(String label, Object value, String prefix, String sub) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("label", label);
        m.put("value", value == null ? 0 : value);
        m.put("prefix", prefix);
        m.put("sub", sub);
        return m;
    }

    /** 下钻后第一排 KPI：第二张卡按身份换成该角色真正经营的业务 */
    private List<Map<String, Object>> roleKpis(String name, String code, Map<String, Object> s) {
        String label = "在售货源";
        Object value = s.get("onlineProduct");
        String sub = "该身份发布的在售商品";
        switch (code) {
            case UserRole.INVESTOR:
                label = "发布需求";
                value = s.get("demandCount");
                sub = "该身份发布的采购需求";
                break;
            case UserRole.FUNDER:
                label = "放款笔数";
                value = s.get("loanCount");
                sub = "已完成的放款记录";
                break;
            case UserRole.EXPERT:
                label = "农技文章";
                value = s.get("articleCount");
                sub = "已发布的知识文章";
                break;
            case UserRole.ADMIN:
                label = "管理动作";
                value = s.get("adminLogCount");
                sub = "已记录的管理操作";
                break;
            default:
                break;
        }
        return List.of(
                card(name + "人数", s.get("userCount"), "", "平台内该身份账号数"),
                card(label, value, "", sub),
                card("相关订单", s.get("orderCount"), "", "作为买家或卖家参与"),
                card("相关成交额", s.get("amount"), "¥", "已付款且未取消"));
    }

    /** 下钻后第二排明细：每个身份展示自己真正经营的业务，避免出现整排 0 */
    private List<Map<String, Object>> roleDetails(String code, Map<String, Object> s) {
        switch (code) {
            case UserRole.INVESTOR:
                return List.of(
                        card("已完成订单", s.get("doneCount"), "", "交易已完成"),
                        card("进行中订单", s.get("pendingOrder"), "", "待付款 / 待发货 / 待收货"),
                        card("发布需求", s.get("demandCount"), "", "累计发布的采购需求"),
                        card("待审需求", s.get("pendingDemand"), "", "等待平台审核"));
            case UserRole.FUNDER:
                return List.of(
                        card("累计放款额", s.get("loanAmount"), "¥", "该身份放款记录合计"),
                        card("放款笔数", s.get("loanCount"), "", "已完成的放款"),
                        card("代理银行", s.get("bankCount"), "", "已绑定的代理银行"),
                        card("平台待审融资", s.get("platformPendingApply"), "", "等待资金方审核"));
            case UserRole.EXPERT:
                return List.of(
                        card("农技文章", s.get("articleCount"), "", "已发布的知识文章"),
                        card("累计阅读", s.get("knowledgeViews"), "", "文章被阅读次数"),
                        card("收到预约", s.get("appointCount"), "", "农户发起的咨询预约"),
                        card("待确认预约", s.get("appointPending"), "", "等待专家确认"));
            case UserRole.ADMIN:
                return List.of(
                        card("管理动作", s.get("adminLogCount"), "", "已记录的管理操作"),
                        card("待审商品", s.get("platformPendingProduct"), "", "等待平台审核"),
                        card("待审需求", s.get("platformPendingDemand"), "", "等待平台审核"),
                        card("待审融资", s.get("platformPendingApply"), "", "等待资金方审核"));
            case UserRole.FARMER:
            default:
                return List.of(
                        card("已完成订单", s.get("doneCount"), "", "交易已完成"),
                        card("进行中订单", s.get("pendingOrder"), "", "待付款 / 待发货 / 待收货"),
                        card("融资申请", s.get("applyCount"), "", "累计提交的申请"),
                        card("待审融资", s.get("pendingApply"), "", "等待资金方审核"));
        }
    }

    /** 下钻后的融资状态分布：资金方按放款的申请统计，其余按申请人身份统计 */
    private List<Map<String, Object>> roleFinanceStatus(String role) {
        Map<Integer, String> names = Map.of(
                0, "待审核", 1, "审核通过", 2, "审核驳回", 3, "已放款", 4, "已还清");
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> row : statsMapper.roleFinanceStatus(role)) {
            Object status = row.get("status");
            Object cnt = row.get("cnt");
            Object amount = row.get("amount");
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("name", names.getOrDefault(status == null ? -1 : ((Number) status).intValue(), "未知"));
            item.put("value", cnt == null ? 0 : ((Number) cnt).intValue());
            item.put("amount", amount == null ? 0 : ((Number) amount).doubleValue());
            result.add(item);
        }
        return result;
    }

    /* ---------------- 趋势补零 ---------------- */

    /**
     * 把数据库按天聚合的结果补成连续 span 天的序列，缺的日期补 0，
     * 前端折线图直接按数组顺序画即可。
     */
    private List<Map<String, Object>> buildTrend(List<Map<String, Object>> rows, int span, boolean withAmount) {
        // 该视角下完全没有成交记录时，直接返回空列表，
        // 前端据此渲染为「无数据」空图，而不是画一条全 0 的折线
        if (rows == null || rows.isEmpty()) {
            return new ArrayList<>();
        }

        Map<String, Map<String, Object>> byDay = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            Object dayObj = row.get("day");
            String day = dayObj == null ? "" : String.valueOf(dayObj);
            byDay.put(day, row);
        }

        List<Map<String, Object>> result = new ArrayList<>(span);
        LocalDate today = LocalDate.now();
        for (int i = span - 1; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            String key = d.toString();
            Map<String, Object> row = byDay.get(key);
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("day", d.format(DAY));
            if (row != null) {
                item.put("cnt", num(row, "cnt"));
                if (withAmount) {
                    item.put("amount", num(row, "amount"));
                }
            } else {
                item.put("cnt", 0L);
                if (withAmount) {
                    item.put("amount", 0L);
                }
            }
            result.add(item);
        }
        return result;
    }

    private List<Map<String, Object>> emptyTrend() {
        return new ArrayList<>();
    }

    /* ---------------- 工具 ---------------- */

    private long num(Map<String, Object> row, String key) {
        if (row == null) {
            return 0L;
        }
        Object v = row.get(key);
        if (v == null) {
            return 0L;
        }
        return ((Number) v).longValue();
    }

    private User requireUser(String userId) {
        String id = userId == null ? "" : userId.trim();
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
        return user;
    }
}
