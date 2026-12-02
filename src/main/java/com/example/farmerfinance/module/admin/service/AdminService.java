package com.example.farmerfinance.module.admin.service;

import com.example.farmerfinance.common.constant.UserRole;
import com.example.farmerfinance.common.exception.BusinessException;
import com.example.farmerfinance.module.demand.entity.Demand;
import com.example.farmerfinance.module.demand.mapper.DemandMapper;
import com.example.farmerfinance.module.product.entity.Product;
import com.example.farmerfinance.module.product.mapper.ProductImageMapper;
import com.example.farmerfinance.module.product.mapper.ProductMapper;
import com.example.farmerfinance.module.user.entity.User;
import com.example.farmerfinance.module.user.mapper.AdminLogMapper;
import com.example.farmerfinance.module.user.mapper.UserMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 管理后台业务：商品审核、用户管理
 *
 * 后台接口一律先校验调用者是不是管理员，角色从 X-User-Id 头对应的库里查，
 * 不信任前端传的身份。
 */
@Service
public class AdminService {

    /** 后台列表一次返回的上限，课程项目数据量小，暂不分页 */
    private static final int LIST_LIMIT = 200;

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ProductMapper productMapper;
    private final ProductImageMapper productImageMapper;
    private final UserMapper userMapper;
    private final DemandMapper demandMapper;
    private final AdminLogMapper adminLogMapper;

    public AdminService(ProductMapper productMapper,
                        ProductImageMapper productImageMapper,
                        UserMapper userMapper,
                        DemandMapper demandMapper,
                        AdminLogMapper adminLogMapper) {
        this.productMapper = productMapper;
        this.productImageMapper = productImageMapper;
        this.userMapper = userMapper;
        this.demandMapper = demandMapper;
        this.adminLogMapper = adminLogMapper;
    }

    /**
     * 记一条管理动作，个人主页的「最近管理动作」读这张表
     */
    private void log(String adminId, String action, String targetType,
                     String targetId, String targetName, String reason) {
        adminLogMapper.insert(com.example.farmerfinance.common.util.IdUtil.next("AL"),
                adminId, action, targetType, targetId, targetName, reason);
    }

    /**
     * 后台顶部的统计数字与左/顶部待审角标
     */
    public Map<String, Object> stats(String userId) {
        requireAdmin(userId);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("pendingProduct", productMapper.countByAudit(0));
        data.put("passedProduct", productMapper.countByAudit(1));
        data.put("rejectedProduct", productMapper.countByAudit(2));
        data.put("pendingDemand", demandMapper.countByAudit(0));
        data.put("passedDemand", demandMapper.countByAudit(1));
        data.put("rejectedDemand", demandMapper.countByAudit(2));
        data.put("roleCounts", roleCounts());

        int totalUser = 0;
        Map<String, Object> counts = roleCounts();
        for (Object value : counts.values()) {
            totalUser += ((Number) value).intValue();
        }
        data.put("totalUser", totalUser);
        return data;
    }

    /**
     * 商品审核列表
     *
     * @param auditStatus 0待审核 / 1已通过 / 2已驳回，为空表示全部
     */
    public List<Map<String, Object>> listProducts(String userId, String auditStatus, String keyword) {
        requireAdmin(userId);

        Integer status = parseAuditStatus(auditStatus);
        List<Product> list = productMapper.selectForAdmin(status, trim(keyword), LIST_LIMIT);

        List<Map<String, Object>> result = new ArrayList<>(list.size());
        for (Product p : list) {
            result.add(toProductItem(p));
        }
        return result;
    }

    /**
     * 商品详情：审核时看两张图和完整描述
     */
    public Map<String, Object> productDetail(String userId, String productId) {
        requireAdmin(userId);

        Product p = productMapper.selectById(requireId(productId, "商品"));
        if (p == null) {
            throw new BusinessException("商品不存在或已删除");
        }
        User farmer = userMapper.selectById(p.getUserId());

        Map<String, Object> item = toProductItem(p);
        item.put("farmerName", farmer == null || farmer.getName() == null || farmer.getName().isEmpty()
                ? "未知农户" : farmer.getName());
        item.put("detail", p.getProductDetail());
        item.put("images", productImageMapper.selectUrlsByProductId(p.getId()));
        item.put("farmerPhone", farmer == null ? "" : farmer.getPhone());
        item.put("farmerRole", farmer == null ? "" : farmer.getRole());
        item.put("farmerStatus", farmer == null ? 1 : farmer.getStatus());
        item.put("auditRemark", p.getAuditRemark());
        return item;
    }

    /**
     * 审核商品：auditStatus 1 通过并上架，2 驳回（必须写理由）
     */
    public Map<String, Object> auditProduct(String userId, String productId, Map<String, Object> body) {
        requireAdmin(userId);

        Product product = productMapper.selectById(requireId(productId, "商品"));
        if (product == null) {
            throw new BusinessException("商品不存在或已删除");
        }

        String raw = body == null ? "" : trim(String.valueOf(body.get("auditStatus")));
        int auditStatus;
        try {
            auditStatus = Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            throw new BusinessException("请选择审核结果");
        }
        if (auditStatus != 1 && auditStatus != 2) {
            throw new BusinessException("审核结果只能是通过或驳回");
        }

        String remark = body == null ? "" : trim(String.valueOf(body.get("remark")));
        if ("null".equals(remark)) {
            remark = "";
        }
        if (auditStatus == 2) {
            if (remark.isEmpty()) {
                throw new BusinessException("驳回时请填写原因，方便农户修改");
            }
            if (remark.length() > 100) {
                throw new BusinessException("驳回原因不超过 100 字");
            }
        } else {
            remark = "";
        }

        int rows = productMapper.updateAudit(product.getId(), auditStatus, remark.isEmpty() ? null : remark,
                LocalDateTime.now());
        if (rows == 0) {
            throw new BusinessException("审核失败，请稍后重试");
        }
        log(userId, auditStatus == 1 ? "商品通过" : "商品驳回", "product",
                product.getId(), product.getName(), remark.isEmpty() ? null : remark);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", product.getId());
        data.put("name", product.getName());
        data.put("auditStatus", auditStatus);
        data.put("statusText", auditStatus == 1 ? "已通过" : "已驳回");
        return data;
    }

    /**
     * 上下架：已通过审核的商品才能改，已下架的不能再上架为「审核中」
     */
    public Map<String, Object> updateProductStatus(String userId, String productId, Map<String, Object> body) {
        requireAdmin(userId);

        Product product = productMapper.selectById(requireId(productId, "商品"));
        if (product == null) {
            throw new BusinessException("商品不存在或已删除");
        }
        if (product.getAuditStatus() == null || product.getAuditStatus() != 1) {
            throw new BusinessException("只有审核通过的商品才能上下架");
        }

        String raw = body == null ? "" : trim(String.valueOf(body.get("status")));
        int status;
        try {
            status = Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            throw new BusinessException("请选择上架或下架");
        }
        if (status != 0 && status != 1) {
            throw new BusinessException("状态只能是上架或下架");
        }

        productMapper.updateStatus(product.getId(), status);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", product.getId());
        data.put("status", status);
        data.put("statusText", status == 1 ? "在售" : "已下架");
        return data;
    }

    /**
     * 用户列表 + 各身份人数（顶部比例条用）
     */
    public Map<String, Object> listUsers(String userId, String role, String keyword) {
        requireAdmin(userId);

        String roleFilter = trim(role);
        if (!roleFilter.isEmpty() && !UserRole.isValid(roleFilter)) {
            throw new BusinessException("身份参数不正确");
        }

        List<User> list = userMapper.selectForAdmin(roleFilter, trim(keyword), LIST_LIMIT);

        List<Map<String, Object>> result = new ArrayList<>(list.size());
        for (User u : list) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", u.getId());
            item.put("name", u.getName() == null || u.getName().isEmpty() ? "未命名" : u.getName());
            item.put("phone", u.getPhone());
            item.put("role", u.getRole());
            item.put("status", u.getStatus());
            item.put("createdAt", u.getCreatedAt() == null ? "" : u.getCreatedAt().format(DT));
            result.add(item);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("list", result);
        data.put("roleCounts", roleCounts());
        return data;
    }

    /**
     * 启用或禁用账号：不能动自己，也不能禁用其他管理员，避免把后台锁死
     */
    public Map<String, Object> updateUserStatus(String userId, String targetId, Map<String, Object> body) {
        User admin = requireAdmin(userId);

        User target = userMapper.selectById(requireId(targetId, "用户"));
        if (target == null) {
            throw new BusinessException("用户不存在");
        }
        if (admin.getId().equals(target.getId())) {
            throw new BusinessException("不能修改自己的账号状态");
        }
        if ("ADMIN".equals(target.getRole())) {
            throw new BusinessException("管理员账号不允许禁用");
        }

        String raw = body == null ? "" : trim(String.valueOf(body.get("status")));
        int status;
        try {
            status = Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            throw new BusinessException("请选择启用或禁用");
        }
        if (status != 0 && status != 1) {
            throw new BusinessException("状态只能是启用或禁用");
        }

        userMapper.updateStatus(target.getId(), status);
        log(admin.getId(), status == 1 ? "启用账号" : "禁用账号", "user",
                target.getId(), target.getName(), null);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", target.getId());
        data.put("status", status);
        data.put("statusText", status == 1 ? "已启用" : "已禁用");
        return data;
    }

    /* ---------------- 内部方法 ---------------- */

    /**
     * 需求审核列表
     */
    public List<Map<String, Object>> listDemands(String userId, String auditStatus, String keyword) {
        requireAdmin(userId);

        Integer status = parseAuditStatus(auditStatus);
        List<Demand> list = demandMapper.selectForAdmin(status, trim(keyword), LIST_LIMIT);

        List<Map<String, Object>> result = new ArrayList<>(list.size());
        for (Demand d : list) {
            result.add(toDemandItem(d));
        }
        return result;
    }

    /**
     * 审核需求：auditStatus 1 通过，2 驳回（必须写理由）
     */
    public Map<String, Object> auditDemand(String userId, String demandId, Map<String, Object> body) {
        requireAdmin(userId);

        Demand d = demandMapper.selectById(requireId(demandId, "需求"));
        if (d == null) {
            throw new BusinessException("需求不存在或已删除");
        }

        String raw = body == null ? "" : trim(String.valueOf(body.get("auditStatus")));
        int auditStatus;
        try {
            auditStatus = Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            throw new BusinessException("请选择审核结果");
        }
        if (auditStatus != 1 && auditStatus != 2) {
            throw new BusinessException("审核结果只能是通过或驳回");
        }

        String remark = body == null ? "" : trim(String.valueOf(body.get("remark")));
        if ("null".equals(remark)) {
            remark = "";
        }
        if (auditStatus == 2) {
            if (remark.isEmpty()) {
                throw new BusinessException("驳回时请填写原因");
            }
            if (remark.length() > 200) {
                throw new BusinessException("驳回原因不超过 200 字");
            }
        } else {
            remark = "";
        }

        demandMapper.updateAudit(d.getId(), auditStatus, remark.isEmpty() ? null : remark, LocalDateTime.now());
        log(userId, auditStatus == 1 ? "需求通过" : "需求驳回", "demand",
                d.getId(), d.getTitle(), remark.isEmpty() ? null : remark);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", d.getId());
        data.put("title", d.getTitle());
        data.put("auditStatus", auditStatus);
        data.put("statusText", auditStatus == 1 ? "已通过" : "已驳回");
        return data;
    }

    private Map<String, Object> toDemandItem(Demand d) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", d.getId());
        item.put("title", d.getTitle());
        item.put("category", d.getCategory());
        item.put("quantity", d.getQuantity());
        item.put("unit", d.getUnit());
        item.put("expectPrice", d.getExpectPrice());
        item.put("deadline", d.getDeadline() == null ? "" : d.getDeadline().toString());
        item.put("content", d.getContent() == null ? "" : d.getContent());
        item.put("publisherName", d.getPublisherName() == null ? "平台用户" : d.getPublisherName());
        item.put("publisherPhone", d.getPublisherPhone() == null ? "" : d.getPublisherPhone());
        item.put("auditStatus", d.getAuditStatus());
        item.put("auditRemark", d.getAuditRemark());
        item.put("createdAt", d.getCreatedAt() == null ? "" : d.getCreatedAt().format(DT));
        return item;
    }

    private Map<String, Object> toProductItem(Product p) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", p.getId());
        item.put("name", p.getName());
        item.put("category", p.getCategory());
        item.put("price", p.getPrice());
        item.put("unit", p.getUnit());
        item.put("stock", p.getStock());
        item.put("cover", p.getCover());
        item.put("farmerName", p.getFarmerName() == null ? "未知农户" : p.getFarmerName());
        item.put("auditStatus", p.getAuditStatus());
        item.put("status", p.getStatus());
        item.put("statusText", statusText(p));
        item.put("listedAt", p.getListedAt() == null ? "" : p.getListedAt().format(DT));
        return item;
    }

    private String statusText(Product p) {
        Integer audit = p.getAuditStatus();
        if (audit != null && audit == 0) {
            return "待审核";
        }
        if (audit != null && audit == 2) {
            return "已驳回";
        }
        return p.getStatus() != null && p.getStatus() == 1 ? "在售" : "已下架";
    }

    /** 五种身份的人数，缺的补 0，前端直接取用 */
    private Map<String, Object> roleCounts() {
        Map<String, Object> counts = new LinkedHashMap<>();
        for (String role : List.of("FARMER", "INVESTOR", "FUNDER", "EXPERT", "ADMIN")) {
            counts.put(role, 0);
        }
        for (Map<String, Object> row : userMapper.countByRole()) {
            Object role = row.get("role");
            Object cnt = row.get("cnt");
            if (role != null && cnt != null) {
                counts.put(String.valueOf(role), ((Number) cnt).intValue());
            }
        }
        return counts;
    }

    private Integer parseAuditStatus(String raw) {
        String s = trim(raw);
        if (s.isEmpty()) {
            return null;
        }
        try {
            int value = Integer.parseInt(s);
            if (value < 0 || value > 2) {
                throw new BusinessException("审核状态参数不正确");
            }
            return value;
        } catch (NumberFormatException e) {
            throw new BusinessException("审核状态参数不正确");
        }
    }

    private String requireId(String id, String what) {
        String s = trim(id);
        if (s.isEmpty()) {
            throw new BusinessException("请选择要操作的" + what);
        }
        return s;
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
        if (!"ADMIN".equals(user.getRole())) {
            throw new BusinessException("只有管理员可以访问管理后台");
        }
        return user;
    }

    private String trim(String raw) {
        return raw == null ? "" : raw.trim();
    }
}
