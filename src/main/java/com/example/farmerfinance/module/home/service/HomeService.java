package com.example.farmerfinance.module.home.service;

import com.example.farmerfinance.common.constant.UserRole;
import com.example.farmerfinance.common.exception.BusinessException;
import com.example.farmerfinance.module.home.mapper.HomeMapper;
import com.example.farmerfinance.module.user.entity.User;
import com.example.farmerfinance.module.user.mapper.UserMapper;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 首页待办业务
 *
 * 待办由业务表实时聚合得出，不做持久化：
 * 用户把对应业务处理掉之后，计数自然归零，该条待办就不再返回，
 * 所以不存在"手动标记已处理"的需要。
 */
@Service
public class HomeService {

    private final HomeMapper homeMapper;
    private final UserMapper userMapper;

    public HomeService(HomeMapper homeMapper, UserMapper userMapper) {
        this.homeMapper = homeMapper;
        this.userMapper = userMapper;
    }

    /**
     * 当前登录用户的待办列表，只返回数量大于 0 的条目
     */
    public List<Map<String, Object>> todos(String userId) {
        User user = requireUser(userId);
        List<Map<String, Object>> list = new ArrayList<>();

        switch (user.getRole()) {
            case UserRole.FARMER: {
                Map<String, Object> row = homeMapper.farmerTodo(user.getId());
                add(list, "order-ship", "待发货订单", num(row, "pendingShip"), "/orders");
                add(list, "fin-pending", "融资申请审核中", num(row, "financePending"), "/finance/apply");
                add(list, "fin-reject", "融资申请被驳回，待补充材料", num(row, "financeRejected"), "/finance/apply");
                add(list, "message", "未读消息", num(row, "unread"), "/messages");
                break;
            }
            case UserRole.INVESTOR: {
                Map<String, Object> row = homeMapper.investorTodo(user.getId());
                add(list, "order-pay", "待付款订单", num(row, "pendingPay"), "/orders");
                add(list, "order-receive", "待收货订单", num(row, "pendingReceive"), "/orders");
                add(list, "demand-audit", "采购需求待审核", num(row, "demandPending"), "/demands");
                add(list, "message", "未读消息", num(row, "unread"), "/messages");
                break;
            }
            case UserRole.FUNDER: {
                Map<String, Object> row = homeMapper.funderTodo(user.getId());
                add(list, "fin-audit", "融资申请待审核", num(row, "pendingAudit"), "/finance/audit");
                add(list, "fin-lend", "审核通过待放款", num(row, "pendingLend"), "/finance/audit");
                add(list, "message", "未读消息", num(row, "unread"), "/messages");
                break;
            }
            case UserRole.EXPERT: {
                Map<String, Object> row = homeMapper.expertTodo(user.getId());
                add(list, "appoint-confirm", "预约待确认", num(row, "pendingAppoint"), "/appoints");
                add(list, "message-reply", "农户提问待答复", num(row, "pendingReply"), "/messages");
                add(list, "article-draft", "知识文章草稿待发布", num(row, "draftArticle"), "/knowledge");
                add(list, "message", "未读消息", num(row, "unread"), "/messages");
                break;
            }
            case UserRole.ADMIN: {
                Map<String, Object> row = homeMapper.adminTodo(user.getId());
                add(list, "product-audit", "商品待上架审核", num(row, "pendingProduct"), "/admin/products");
                add(list, "demand-audit", "需求待审核", num(row, "pendingDemand"), "/admin/demands");
                add(list, "fin-audit", "融资申请待审核", num(row, "pendingFinance"), "/finance/audit");
                add(list, "message", "未读消息", num(row, "unread"), "/messages");
                break;
            }
            default:
                break;
        }

        return list;
    }

    private void add(List<Map<String, Object>> list, String key, String label, long count, String path) {
        if (count <= 0) {
            return;
        }
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("key", key);
        item.put("label", label);
        item.put("count", count);
        item.put("path", path);
        list.add(item);
    }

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
