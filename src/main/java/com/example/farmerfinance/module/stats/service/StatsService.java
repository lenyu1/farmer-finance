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
     * @param type 买卖视角：sale 销售/卖出（默认）、purchase 进货/买入
     */
    public Map<String, Object> dashboard(String userId, Integer days, String type) {
        User user = requireUser(userId);

        int span = days == null ? TREND_DAYS : days;
        if (span < 1) {
            span = 1;
        } else if (span > 90) {
            span = 90;
        }

        // 买卖方向：purchase = 进货（按 buyer_id），其余一律 sale = 销售（按 seller_id）
        String direction = "purchase".equalsIgnoreCase(type) ? "purchase" : "sale";

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("role", user.getRole());
        data.put("userName", user.getName() == null || user.getName().isEmpty()
                ? user.getPhone() : user.getName());
        data.put("days", span);
        data.put("type", direction);

        LocalDateTime start = LocalDate.now().minusDays(span - 1L).atStartOfDay();

        switch (user.getRole()) {
            case UserRole.ADMIN:
                data.put("overview", adminOverview());
                data.put("trend", buildTrend(statsMapper.salesTrend(start, "all", null), span, true));
                data.put("roleDist", roleDist());
                data.put("category", statsMapper.categorySales("all", null));
                data.put("rank", statsMapper.productRank("all", null, RANK_LIMIT));
                data.put("todo", adminTodo());
                data.put("financeStatus", financeStatus("ADMIN", null));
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
