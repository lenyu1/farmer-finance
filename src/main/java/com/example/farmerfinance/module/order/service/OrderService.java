package com.example.farmerfinance.module.order.service;

import com.example.farmerfinance.common.exception.BusinessException;
import com.example.farmerfinance.common.util.IdUtil;
import com.example.farmerfinance.module.cart.mapper.CartMapper;
import com.example.farmerfinance.module.order.entity.Order;
import com.example.farmerfinance.module.order.mapper.OrderMapper;
import com.example.farmerfinance.module.product.entity.Product;
import com.example.farmerfinance.module.product.mapper.ProductMapper;
import com.example.farmerfinance.module.user.entity.User;
import com.example.farmerfinance.module.user.mapper.UserMapper;
import com.example.farmerfinance.module.wallet.service.WalletService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 订单业务
 *
 * 设计要点：
 * 1. 一个订单只含一件商品，商品名/单位/单价都在下单时存快照，所以没有订单明细表；
 *    购物车勾选多件结算时，按商品拆成多笔订单，前端提示「已生成 N 笔订单」。
 * 2. 状态机 0待付款 → 1待发货 → 2待收货 → 3已完成，0/1 可以取消变成 4。
 *    买家能付款、取消、确认收货；卖家只能发货；每个动作都校验当前状态，避免重复推进。
 * 3. 库存用 stock >= count 的条件更新来扣，并发下不会超卖；取消订单再把货还回去。
 * 4. 农户既买也卖，所以列表用 side（buy/sell）切 buyer_id / seller_id，其余条件共用。
 */
@Service
public class OrderService {

    /** 一次最多结算几件商品，防止误点把几十件一起下单 */
    private static final int MAX_ITEMS = 20;

    /** 单行数量上限 */
    private static final int MAX_COUNT = 9999;

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final OrderMapper orderMapper;
    private final ProductMapper productMapper;
    private final UserMapper userMapper;
    private final CartMapper cartMapper;
    private final WalletService walletService;

    public OrderService(OrderMapper orderMapper,
                        ProductMapper productMapper,
                        UserMapper userMapper,
                        CartMapper cartMapper,
                        WalletService walletService) {
        this.orderMapper = orderMapper;
        this.productMapper = productMapper;
        this.userMapper = userMapper;
        this.cartMapper = cartMapper;
        this.walletService = walletService;
    }

    /**
     * 下单（结算）
     *
     * @param body { items: [{ productId, count, cartId? }], receiverName, receiverPhone, address, remark }
     */
    @Transactional
    public Map<String, Object> create(String userId, Map<String, Object> body) {
        User me = requireUser(userId);
        if (body == null) {
            throw new BusinessException("请求参数不能为空");
        }

        String receiverName = text(body.get("receiverName"));
        if (receiverName.isEmpty()) {
            throw new BusinessException("请填写收货人");
        }
        if (receiverName.length() > 20) {
            throw new BusinessException("收货人最多 20 个字");
        }

        String receiverPhone = text(body.get("receiverPhone"));
        if (!receiverPhone.matches("^\\d{11}$")) {
            throw new BusinessException("请填写 11 位手机号");
        }

        String address = text(body.get("address"));
        if (address.isEmpty()) {
            throw new BusinessException("请填写收货地址");
        }
        if (address.length() < 5) {
            throw new BusinessException("收货地址太短，请写到门牌号");
        }
        if (address.length() > 200) {
            throw new BusinessException("收货地址最多 200 个字");
        }

        String remark = text(body.get("remark"));
        if (remark.length() > 200) {
            throw new BusinessException("订单备注最多 200 个字");
        }

        Object rawItems = body.get("items");
        if (!(rawItems instanceof List) || ((List<?>) rawItems).isEmpty()) {
            throw new BusinessException("请选择要结算的商品");
        }
        List<?> items = (List<?>) rawItems;
        if (items.size() > MAX_ITEMS) {
            throw new BusinessException("一次最多结算 " + MAX_ITEMS + " 件商品");
        }

        List<Map<String, Object>> created = new ArrayList<>(items.size());
        BigDecimal sum = BigDecimal.ZERO;
        LocalDateTime now = LocalDateTime.now();
        // 购物车页的「下单后保留购物车」开关：开了就不清已下单的那几行
        boolean keepCart = truthy(body.get("keepCart"));

        for (Object raw : items) {
            if (!(raw instanceof Map)) {
                throw new BusinessException("商品参数格式不正确");
            }
            Map<?, ?> item = (Map<?, ?>) raw;

            String productId = text(item.get("productId"));
            if (productId.isEmpty()) {
                throw new BusinessException("请选择要结算的商品");
            }

            int count = parseCount(item.get("count"));
            Product product = productMapper.selectById(productId);
            if (product == null) {
                throw new BusinessException("商品不存在或已删除");
            }
            if (me.getId().equals(product.getUserId())) {
                throw new BusinessException("不能购买自己发布的货源");
            }
            if (product.getAuditStatus() == null || product.getAuditStatus() != 1) {
                throw new BusinessException("「" + product.getName() + "」还未通过平台审核");
            }
            if (product.getStatus() == null || product.getStatus() != 1) {
                throw new BusinessException("「" + product.getName() + "」已下架");
            }
            if (product.getStock() == null || product.getStock() < count) {
                throw new BusinessException("「" + product.getName() + "」库存仅剩 "
                        + (product.getStock() == null ? 0 : product.getStock()) + " " + product.getUnit());
            }

            // 先扣库存：条件更新返回 0 说明同时被人买走了，整单回滚
            if (productMapper.decreaseStock(product.getId(), count) == 0) {
                throw new BusinessException("「" + product.getName() + "」库存不足，请调整数量");
            }

            BigDecimal unitPrice = product.getPrice() == null ? BigDecimal.ZERO : product.getPrice();
            BigDecimal total = unitPrice.multiply(BigDecimal.valueOf(count)).setScale(2, RoundingMode.HALF_UP);

            Order order = new Order();
            order.setId(IdUtil.next("O"));
            order.setSellerId(product.getUserId());
            order.setBuyerId(me.getId());
            order.setProductId(product.getId());
            order.setProductName(product.getName());
            order.setCount(count);
            order.setUnit(product.getUnit());
            order.setUnitPrice(unitPrice);
            order.setTotalAmount(total);
            order.setAddress(address);
            order.setReceiverName(receiverName);
            order.setReceiverPhone(receiverPhone);
            order.setOrderStatus(0);
            order.setPayStatus(0);
            order.setRemark(remark.isEmpty() ? null : remark);
            order.setCreatedAt(now);
            orderMapper.insert(order);

            // 从购物车结算的，默认把这行清掉；开了「保留购物车」就留着
            // 单品直接买的没有 cartId
            String cartId = text(item.get("cartId"));
            if (!cartId.isEmpty() && !keepCart) {
                cartMapper.deleteById(cartId, me.getId());
            }

            sum = sum.add(total);

            Map<String, Object> brief = new LinkedHashMap<>();
            brief.put("id", order.getId());
            brief.put("productName", order.getProductName());
            brief.put("count", count);
            brief.put("unit", order.getUnit());
            brief.put("totalAmount", total);
            brief.put("status", 0);
            brief.put("statusText", statusText(0));
            created.add(brief);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("orders", created);
        data.put("count", created.size());
        data.put("totalAmount", sum.setScale(2, RoundingMode.HALF_UP));
        data.put("keepCart", keepCart);
        return data;
    }

    /**
     * 订单列表
     *
     * @param side      buy=我买到的（默认），sell=我卖出的
     * @param status    订单状态，空表示全部
     * @param startDate 下单日期下界 yyyy-MM-dd，可空
     * @param endDate   下单日期上界 yyyy-MM-dd（含当天），可空
     */
    public Map<String, Object> list(String userId,
                                    String side,
                                    Integer status,
                                    String startDate,
                                    String endDate,
                                    Integer page,
                                    Integer size) {
        User me = requireUser(userId);
        boolean sell = "sell".equalsIgnoreCase(text(side));

        if (status != null && (status < 0 || status > 4)) {
            throw new BusinessException("订单状态不正确");
        }

        LocalDate from = parseDate(startDate, "开始日期");
        LocalDate to = parseDate(endDate, "结束日期");
        if (from != null && to != null && from.isAfter(to)) {
            throw new BusinessException("开始日期不能晚于结束日期");
        }
        LocalDateTime startTime = from == null ? null : from.atStartOfDay();
        // 上界用「次日零点，不含」，这样结束日期当天的单子也算进来
        LocalDateTime endTime = to == null ? null : to.plusDays(1).atStartOfDay();

        int p = page == null || page < 1 ? 1 : page;
        int s = size == null || size < 1 ? 10 : Math.min(size, 20);
        int offset = (p - 1) * s;

        List<Order> rows = orderMapper.selectPage(me.getId(), sell, status, startTime, endTime, offset, s);
        int total = orderMapper.countPage(me.getId(), sell, status, startTime, endTime);

        List<Map<String, Object>> items = new ArrayList<>(rows.size());
        for (Order o : rows) {
            items.add(toItem(o, sell));
        }

        Map<String, Integer> counts = emptyCounts();
        int all = 0;
        for (Map<String, Object> row : orderMapper.countByStatus(me.getId(), sell, startTime, endTime)) {
            Object st = row.get("status");
            Object cnt = row.get("cnt");
            int statusValue = st == null ? -1 : Integer.parseInt(String.valueOf(st));
            int countValue = cnt == null ? 0 : Integer.parseInt(String.valueOf(cnt));
            if (statusValue >= 0 && statusValue <= 4) {
                counts.put(String.valueOf(statusValue), countValue);
            }
            all += countValue;
        }
        counts.put("all", all);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("items", items);
        data.put("page", p);
        data.put("size", s);
        data.put("total", total);
        data.put("hasMore", (long) p * s < total);
        data.put("counts", counts);
        data.put("amount", orderMapper.sumPaidAmount(me.getId(), sell, startTime, endTime)
                .setScale(2, RoundingMode.HALF_UP));
        data.put("side", sell ? "sell" : "buy");
        return data;
    }

    /**
     * 订单详情：只有买卖双方能看，带一条简化时间线
     */
    public Map<String, Object> detail(String userId, String orderId) {
        User me = requireUser(userId);
        Order order = requireOrder(orderId);
        boolean sell = me.getId().equals(order.getSellerId());
        if (!sell && !me.getId().equals(order.getBuyerId())) {
            throw new BusinessException("只能查看自己的订单");
        }

        Map<String, Object> data = toItem(order, sell);
        data.put("timeline", timeline(order, sell));
        return data;
    }

    /**
     * 买家付款：先校验支付密码，再从钱包余额扣款；扣款失败（余额不足）连同状态变更一起回滚
     */
    @Transactional
    public Map<String, Object> pay(String userId, String orderId, String payPassword) {
        User me = requireUser(userId);
        Order order = requireOrder(orderId);
        requireBuyer(me, order);

        if (order.getOrderStatus() != null && order.getOrderStatus() == 1) {
            throw new BusinessException("该订单已经付过款了");
        }
        if (order.getOrderStatus() == null || order.getOrderStatus() != 0) {
            throw new BusinessException("当前状态不能付款");
        }
        // 支付密码校验放在状态变更之前，密码不对不产生任何副作用
        walletService.verifyPayPassword(me.getId(), payPassword);

        apply(order, 0, 1, 1, null, null);
        // 先推进状态再扣款，扣款抛异常时整个事务回滚，不会出现「付了款没扣钱」
        walletService.deductForOrder(me.getId(), order.getTotalAmount(), order.getId(), goodsBrief(order));

        Map<String, Object> data = brief(orderId);
        data.put("paidAmount", order.getTotalAmount());
        data.put("balance", walletService.balanceOf(me.getId()));
        return data;
    }

    /**
     * 买家取消：未付款、待发货都能取消；已发货只能和农户协商
     */
    @Transactional
    public Map<String, Object> cancel(String userId, String orderId) {
        User me = requireUser(userId);
        Order order = requireOrder(orderId);
        requireBuyer(me, order);

        Integer status = order.getOrderStatus();
        if (status == null || (status != 0 && status != 1)) {
            if (status != null && status == 2) {
                throw new BusinessException("农户已发货，不能直接取消，请联系农户协商");
            }
            if (status != null && status == 3) {
                throw new BusinessException("订单已完成，不能取消");
            }
            throw new BusinessException("该订单已取消");
        }

        boolean paid = order.getPayStatus() != null && order.getPayStatus() == 1;
        apply(order, status, 4, paid ? 2 : 0, null, LocalDateTime.now());
        // 取消后把货还回库存
        productMapper.increaseStock(order.getProductId(), order.getCount());
        // 已付款的订单，钱原路退回买家钱包并记一条退款流水
        if (paid) {
            walletService.refundOrder(order.getBuyerId(), order.getTotalAmount(), order.getId(), goodsBrief(order));
        }

        Map<String, Object> data = brief(orderId);
        if (paid) {
            data.put("refundAmount", order.getTotalAmount());
            data.put("balance", walletService.balanceOf(order.getBuyerId()));
        }
        return data;
    }

    /**
     * 卖家发货：只有已付款（待发货）的订单能发货
     */
    @Transactional
    public Map<String, Object> ship(String userId, String orderId) {
        User me = requireUser(userId);
        Order order = requireOrder(orderId);

        if (!me.getId().equals(order.getSellerId())) {
            throw new BusinessException("只有卖家可以发货");
        }
        Integer status = order.getOrderStatus();
        if (status == null || status == 0) {
            throw new BusinessException("买家还没付款，暂时不能发货");
        }
        if (status == 2) {
            throw new BusinessException("这单已经发过货了");
        }
        if (status != 1) {
            throw new BusinessException("当前状态不能发货");
        }
        apply(order, 1, 2, null, LocalDateTime.now(), null);
        return brief(orderId);
    }

    /**
     * 买家确认收货：确认后订单完成，评论资格随之生效
     */
    @Transactional
    public Map<String, Object> confirm(String userId, String orderId) {
        User me = requireUser(userId);
        Order order = requireOrder(orderId);
        requireBuyer(me, order);

        Integer status = order.getOrderStatus();
        if (status == null || status != 2) {
            if (status != null && status == 3) {
                throw new BusinessException("订单已完成");
            }
            if (status != null && status == 1) {
                throw new BusinessException("农户还没发货，再等等");
            }
            throw new BusinessException("当前状态不能确认收货");
        }
        apply(order, 2, 3, null, null, LocalDateTime.now());
        // 确认收货即结算：货款进卖家钱包，卖家流水里显示为「卖货收款」
        walletService.creditOrder(order.getSellerId(), order.getTotalAmount(), order.getId(), goodsBrief(order));

        Map<String, Object> data = brief(orderId);
        data.put("income", order.getTotalAmount());
        return data;
    }

    /**
     * 买卖两边的状态计数，首页「我的交易」四格用
     */
    public Map<String, Object> counts(String userId) {
        User me = requireUser(userId);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("buy", countSide(me.getId(), false));
        data.put("sell", countSide(me.getId(), true));
        return data;
    }

    /* ---------------- 内部 ---------------- */

    private Map<String, Object> countSide(String userId, boolean sell) {
        Map<String, Integer> counts = emptyCounts();
        int all = 0;
        for (Map<String, Object> row : orderMapper.countByStatus(userId, sell, null, null)) {
            int statusValue = row.get("status") == null ? -1 : Integer.parseInt(String.valueOf(row.get("status")));
            int countValue = row.get("cnt") == null ? 0 : Integer.parseInt(String.valueOf(row.get("cnt")));
            if (statusValue >= 0 && statusValue <= 4) {
                counts.put(String.valueOf(statusValue), countValue);
            }
            all += countValue;
        }
        counts.put("all", all);

        Map<String, Object> side = new LinkedHashMap<>();
        side.put("all", all);
        side.put("waitPay", counts.get("0"));
        side.put("waitShip", counts.get("1"));
        side.put("waitReceive", counts.get("2"));
        side.put("finished", counts.get("3"));
        side.put("canceled", counts.get("4"));
        return side;
    }

    private Map<String, Integer> emptyCounts() {
        Map<String, Integer> counts = new LinkedHashMap<>();
        counts.put("0", 0);
        counts.put("1", 0);
        counts.put("2", 0);
        counts.put("3", 0);
        counts.put("4", 0);
        return counts;
    }

    private void apply(Order order, int fromStatus, int toStatus, Integer payStatus,
                       LocalDateTime shippedAt, LocalDateTime finishedAt) {
        int rows = orderMapper.updateStatus(order.getId(), fromStatus, toStatus, payStatus, shippedAt, finishedAt);
        if (rows == 0) {
            throw new BusinessException("订单状态已变化，请刷新后重试");
        }
    }

    /**
     * 钱包流水里的商品摘要，如「五常稻花香大米 × 200 斤」
     */
    private String goodsBrief(Order o) {
        int count = o.getCount() == null ? 0 : o.getCount();
        String unit = o.getUnit() == null ? "" : o.getUnit();
        return o.getProductName() + " × " + count + unit;
    }

    private Map<String, Object> brief(String orderId) {
        Order fresh = orderMapper.selectById(orderId);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", fresh.getId());
        data.put("status", fresh.getOrderStatus());
        data.put("statusText", statusText(fresh.getOrderStatus()));
        return data;
    }

    private Map<String, Object> toItem(Order o, boolean sell) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", o.getId());
        item.put("side", sell ? "sell" : "buy");
        item.put("productId", o.getProductId());
        item.put("productName", o.getProductName());
        item.put("productCover", o.getProductCover());
        item.put("count", o.getCount());
        item.put("unit", o.getUnit());
        item.put("unitPrice", o.getUnitPrice());
        item.put("totalAmount", o.getTotalAmount());
        item.put("address", o.getAddress());
        item.put("receiverName", o.getReceiverName());
        item.put("receiverPhone", maskPhone(o.getReceiverPhone()));
        item.put("remark", o.getRemark());
        item.put("status", o.getOrderStatus());
        item.put("statusText", statusText(o.getOrderStatus()));
        item.put("payStatus", o.getPayStatus());
        item.put("peerId", sell ? o.getBuyerId() : o.getSellerId());
        item.put("peerName", sell ? nameOr(o.getBuyerName()) : nameOr(o.getSellerName()));
        item.put("createdAt", format(o.getCreatedAt()));
        item.put("shippedAt", format(o.getShippedAt()));
        item.put("finishedAt", format(o.getFinishedAt()));
        return item;
    }

    private List<Map<String, Object>> timeline(Order o, boolean sell) {
        List<Map<String, Object>> list = new ArrayList<>();
        list.add(step("提交订单", format(o.getCreatedAt()), true));

        boolean canceled = o.getOrderStatus() != null && o.getOrderStatus() == 4;
        boolean paid = o.getPayStatus() != null && (o.getPayStatus() == 1 || o.getPayStatus() == 2);
        list.add(step("买家付款", "", paid));
        list.add(step("农户发货", format(o.getShippedAt()), o.getShippedAt() != null));
        list.add(step("确认收货", format(o.getFinishedAt()),
                o.getOrderStatus() != null && o.getOrderStatus() == 3));
        if (canceled) {
            list.add(step("订单已取消", format(o.getFinishedAt()), true));
        }
        return list;
    }

    private Map<String, Object> step(String text, String time, boolean done) {
        Map<String, Object> step = new LinkedHashMap<>();
        step.put("text", text);
        step.put("time", time == null ? "" : time);
        step.put("done", done);
        return step;
    }

    private Order requireOrder(String orderId) {
        if (orderId == null || orderId.isBlank()) {
            throw new BusinessException("请选择订单");
        }
        Order order = orderMapper.selectById(orderId.trim());
        if (order == null) {
            throw new BusinessException("订单不存在或已删除");
        }
        return order;
    }

    private void requireBuyer(User me, Order order) {
        if (!me.getId().equals(order.getBuyerId())) {
            throw new BusinessException("只有买家可以操作这笔订单");
        }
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

    private int parseCount(Object raw) {
        int count;
        try {
            count = raw == null ? 1 : Integer.parseInt(String.valueOf(raw).trim());
        } catch (NumberFormatException e) {
            throw new BusinessException("采购数量必须是整数");
        }
        if (count < 1) {
            throw new BusinessException("采购数量至少为 1");
        }
        if (count > MAX_COUNT) {
            throw new BusinessException("单笔数量不能超过 " + MAX_COUNT);
        }
        return count;
    }

    private LocalDate parseDate(String raw, String label) {
        String value = text(raw);
        if (value.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(value);
        } catch (DateTimeParseException e) {
            throw new BusinessException(label + "格式不正确，应为 2026-11-15");
        }
    }

    private String statusText(Integer status) {
        if (status == null) {
            return "未知状态";
        }
        switch (status) {
            case 0:
                return "待付款";
            case 1:
                return "待发货";
            case 2:
                return "待收货";
            case 3:
                return "已完成";
            case 4:
                return "已取消";
            default:
                return "未知状态";
        }
    }

    private String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) {
            return phone == null ? "" : phone;
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }

    private String format(LocalDateTime time) {
        return time == null ? "" : time.format(DT);
    }

    private String nameOr(String name) {
        return name == null || name.isBlank() ? "平台用户" : name;
    }

    private String text(Object raw) {
        return raw == null ? "" : String.valueOf(raw).trim();
    }

    /**
     * 开关类参数：请求体里可能是 true / "true" / 1，认不出来一律当 false
     */
    private boolean truthy(Object raw) {
        if (raw == null) {
            return false;
        }
        String value = String.valueOf(raw).trim().toLowerCase();
        return "true".equals(value) || "1".equals(value) || "yes".equals(value) || "on".equals(value);
    }
}
