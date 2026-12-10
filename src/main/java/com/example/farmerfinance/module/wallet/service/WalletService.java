package com.example.farmerfinance.module.wallet.service;

import com.example.farmerfinance.common.exception.BusinessException;
import com.example.farmerfinance.common.util.IdUtil;
import com.example.farmerfinance.module.order.mapper.OrderMapper;
import com.example.farmerfinance.module.user.entity.User;
import com.example.farmerfinance.module.user.mapper.UserMapper;
import com.example.farmerfinance.module.wallet.entity.Bill;
import com.example.farmerfinance.module.wallet.entity.Wallet;
import com.example.farmerfinance.module.wallet.mapper.BillMapper;
import com.example.farmerfinance.module.wallet.mapper.WalletMapper;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 钱包业务
 *
 * 设计要点：
 * 1. 一人一个钱包，首次访问时自动创建（余额 0），注册流程不用改。
 * 2. 余额只通过 addBalance / deductBalance 的条件更新变动，变动前先 SELECT ... FOR UPDATE
 *    锁住钱包行，这样流水里的「交易后余额」不会因为并发算出同一个快照。
 * 3. 每一笔余额变动都写一条 bill，方向由 tradeType 表示，amount 恒为正数。
 *    业务来源（订单付款、卖货收款、充值、提现……）放在 bizType，订单号放 relatedId。
 * 4. 货款入账放在「买家确认收货」那一刻，所以订单已付款未完成的钱算「待结算」，还没进卖家钱包。
 */
@Service
public class WalletService {

    /** 单笔充值 / 提现上限，防止误输入把余额写成天文数字 */
    private static final BigDecimal MAX_TRADE = new BigDecimal("50000");

    /** 单笔最小金额 */
    private static final BigDecimal MIN_TRADE = new BigDecimal("0.01");

    /** 流水业务类型白名单，前端筛选参数非法时直接忽略 */
    private static final Set<String> BIZ_TYPES =
            Set.of("ORDER", "REFUND", "LOAN", "REPAY", "RECHARGE", "WITHDRAW");

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final WalletMapper walletMapper;
    private final BillMapper billMapper;
    private final UserMapper userMapper;
    private final OrderMapper orderMapper;

    public WalletService(WalletMapper walletMapper,
                         BillMapper billMapper,
                         UserMapper userMapper,
                         OrderMapper orderMapper) {
        this.walletMapper = walletMapper;
        this.billMapper = billMapper;
        this.userMapper = userMapper;
        this.orderMapper = orderMapper;
    }

    /* ---------------- 查询 ---------------- */

    /**
     * 钱包概览：余额 + 本月收支 + 累计 + 卖家待结算
     *
     * @param hideRecharge true 表示「不查看充值」：本月入账、累计入账都不含充值金额，
     *                     余额本身不受影响（钱确实在钱包里），只是不计入收入统计
     */
    public Map<String, Object> overview(String userId, boolean hideRecharge) {
        User me = requireUser(userId);
        Wallet wallet = getOrCreate(me.getId());

        LocalDateTime monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        // 入账取两次：含充值 / 不含充值，差值就是充值金额，前端用来提示「已排除多少」
        BigDecimal monthInAll = nz(billMapper.sumAmount(me.getId(), "入账", monthStart, null, false));
        BigDecimal monthInReal = nz(billMapper.sumAmount(me.getId(), "入账", monthStart, null, true));
        BigDecimal totalInAll = nz(billMapper.sumAmount(me.getId(), "入账", null, null, false));
        BigDecimal totalInReal = nz(billMapper.sumAmount(me.getId(), "入账", null, null, true));
        BigDecimal monthIn = hideRecharge ? monthInReal : monthInAll;
        BigDecimal totalIn = hideRecharge ? totalInReal : totalInAll;
        // 充值只进不出，出账口径与开关无关
        BigDecimal monthOut = nz(billMapper.sumAmount(me.getId(), "出账", monthStart, null, false));
        BigDecimal totalOut = nz(billMapper.sumAmount(me.getId(), "出账", null, null, false));
        BigDecimal pending = nz(orderMapper.sumPendingSettle(me.getId()));

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("balance", scale(nz(wallet.getBalance())));
        data.put("frozenAmount", scale(nz(wallet.getFrozenAmount())));
        data.put("monthIn", scale(monthIn));
        data.put("monthOut", scale(monthOut));
        data.put("monthNet", scale(monthIn.subtract(monthOut)));
        data.put("totalIn", scale(totalIn));
        data.put("totalOut", scale(totalOut));
        data.put("monthRecharge", scale(monthInAll.subtract(monthInReal)));
        data.put("totalRecharge", scale(totalInAll.subtract(totalInReal)));
        data.put("hideRecharge", hideRecharge);
        data.put("pendingSettle", scale(pending));
        data.put("payPasswordSet", wallet.getPayPassword() != null && !wallet.getPayPassword().isBlank());
        data.put("name", me.getName());
        data.put("role", me.getRole());
        return data;
    }

    /**
     * 流水分页
     *
     * @param tradeType    入账 / 出账，空表示全部
     * @param bizType      业务类型，空表示全部
     * @param hideRecharge true 表示明细里不出现充值记录
     */
    public Map<String, Object> bills(String userId,
                                     String tradeType,
                                     String bizType,
                                     String startDate,
                                     String endDate,
                                     Integer page,
                                     Integer size,
                                     boolean hideRecharge) {
        User me = requireUser(userId);

        String direction = text(tradeType);
        if (!direction.isEmpty() && !"入账".equals(direction) && !"出账".equals(direction)) {
            throw new BusinessException("收支类型不正确");
        }
        String biz = text(bizType).toUpperCase();
        if (!biz.isEmpty() && !BIZ_TYPES.contains(biz)) {
            throw new BusinessException("业务类型不正确");
        }

        LocalDate from = parseDate(startDate, "开始日期");
        LocalDate to = parseDate(endDate, "结束日期");
        if (from != null && to != null && from.isAfter(to)) {
            throw new BusinessException("开始日期不能晚于结束日期");
        }
        LocalDateTime startTime = from == null ? null : from.atStartOfDay();
        LocalDateTime endTime = to == null ? null : to.plusDays(1).atStartOfDay();

        int p = page == null || page < 1 ? 1 : page;
        int s = size == null || size < 1 ? 10 : Math.min(size, 30);
        int offset = (p - 1) * s;

        List<Bill> rows = billMapper.selectPage(me.getId(), direction, biz, startTime, endTime, hideRecharge, offset, s);
        int total = billMapper.countPage(me.getId(), direction, biz, startTime, endTime, hideRecharge);

        List<Map<String, Object>> items = new ArrayList<>(rows.size());
        for (Bill b : rows) {
            items.add(toItem(b));
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("items", items);
        data.put("page", p);
        data.put("size", s);
        data.put("total", total);
        data.put("hasMore", (long) p * s < total);
        data.put("tradeType", direction);
        data.put("bizType", biz);
        return data;
    }

    /**
     * 近 N 个月收支汇总，钱包页「按月查看」用；没有流水的月份补 0，柱状图不会缺柱
     *
     * @param hideRecharge true 表示入账一栏不计充值，和「本月入账」保持同一口径
     */
    public Map<String, Object> monthly(String userId, Integer months, boolean hideRecharge) {
        User me = requireUser(userId);
        int n = months == null || months < 1 ? 6 : Math.min(months, 12);

        YearMonth current = YearMonth.now();
        List<YearMonth> window = new ArrayList<>(n);
        for (int i = n - 1; i >= 0; i--) {
            window.add(current.minusMonths(i));
        }
        LocalDateTime start = window.get(0).atDay(1).atStartOfDay();

        Map<String, Map<String, Object>> found = new LinkedHashMap<>();
        for (Map<String, Object> row : billMapper.selectMonthly(me.getId(), start, hideRecharge)) {
            Object ym = row.get("ym");
            if (ym != null) {
                found.put(String.valueOf(ym), row);
            }
        }

        List<Map<String, Object>> items = new ArrayList<>(n);
        BigDecimal incomeSum = BigDecimal.ZERO;
        BigDecimal outcomeSum = BigDecimal.ZERO;
        for (YearMonth ym : window) {
            String key = ym.toString();
            Map<String, Object> row = found.get(key);
            BigDecimal income = row == null ? BigDecimal.ZERO : nz(toDecimal(row.get("income")));
            BigDecimal outcome = row == null ? BigDecimal.ZERO : nz(toDecimal(row.get("outcome")));
            incomeSum = incomeSum.add(income);
            outcomeSum = outcomeSum.add(outcome);

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("month", key);
            item.put("label", ym.getMonthValue() + " 月");
            item.put("income", scale(income));
            item.put("outcome", scale(outcome));
            item.put("net", scale(income.subtract(outcome)));
            items.add(item);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("items", items);
        data.put("incomeSum", scale(incomeSum));
        data.put("outcomeSum", scale(outcomeSum));
        data.put("net", scale(incomeSum.subtract(outcomeSum)));
        return data;
    }

    /* ---------------- 余额变动 ---------------- */

    /**
     * 充值：模拟充值，不接真实支付通道，金额直接进余额
     */
    @Transactional
    public Map<String, Object> recharge(String userId, Map<String, Object> body) {
        User me = requireUser(userId);
        BigDecimal amount = parseAmount(body == null ? null : body.get("amount"), "充值金额");
        if (amount.compareTo(MIN_TRADE) < 0) {
            throw new BusinessException("充值金额不能小于 0.01 元");
        }
        if (amount.compareTo(MAX_TRADE) > 0) {
            throw new BusinessException("单笔充值不能超过 " + MAX_TRADE.toPlainString() + " 元");
        }

        Wallet wallet = lockWallet(me.getId());
        BigDecimal after = nz(wallet.getBalance()).add(amount);
        walletMapper.addBalance(me.getId(), amount);
        writeBill(me.getId(), "入账", amount, after, "RECHARGE", null, "钱包充值");

        return changeResult(after, amount, "充值成功");
    }

    /**
     * 提现：扣余额写流水。设过支付密码的要校验，没设过的先不拦（可在钱包页设置）
     */
    @Transactional
    public Map<String, Object> withdraw(String userId, Map<String, Object> body) {
        User me = requireUser(userId);
        BigDecimal amount = parseAmount(body == null ? null : body.get("amount"), "提现金额");
        if (amount.compareTo(MIN_TRADE) < 0) {
            throw new BusinessException("提现金额不能小于 0.01 元");
        }
        if (amount.compareTo(MAX_TRADE) > 0) {
            throw new BusinessException("单笔提现不能超过 " + MAX_TRADE.toPlainString() + " 元");
        }

        Wallet wallet = lockWallet(me.getId());
        String saved = wallet.getPayPassword();
        if (saved != null && !saved.isBlank()) {
            String input = text(body.get("payPassword"));
            if (input.isEmpty()) {
                throw new BusinessException("请输入支付密码");
            }
            if (!input.equals(saved)) {
                throw new BusinessException("支付密码不正确");
            }
        }

        BigDecimal balance = nz(wallet.getBalance());
        if (balance.compareTo(amount) < 0) {
            throw new BusinessException("余额不足，当前可提现 " + money(balance) + " 元");
        }
        BigDecimal after = balance.subtract(amount);
        if (walletMapper.deductBalance(me.getId(), amount) == 0) {
            throw new BusinessException("余额不足，请刷新后重试");
        }
        writeBill(me.getId(), "出账", amount, after, "WITHDRAW", null, "提现到银行卡");

        return changeResult(after, amount, "提现申请已提交，预计 T+1 到账");
    }

    /**
     * 设置 / 修改支付密码，6 位数字
     */
    @Transactional
    public Map<String, Object> setPayPassword(String userId, Map<String, Object> body) {
        User me = requireUser(userId);
        String next = text(body == null ? null : body.get("newPassword"));
        if (!next.matches("^\\d{6}$")) {
            throw new BusinessException("支付密码为 6 位数字");
        }

        Wallet wallet = lockWallet(me.getId());
        String saved = wallet.getPayPassword();
        if (saved != null && !saved.isBlank()) {
            String old = text(body.get("oldPassword"));
            if (old.isEmpty()) {
                throw new BusinessException("请输入原支付密码");
            }
            if (!old.equals(saved)) {
                throw new BusinessException("原支付密码不正确");
            }
            if (old.equals(next)) {
                throw new BusinessException("新密码不能与原密码相同");
            }
        }
        walletMapper.updatePayPassword(me.getId(), next);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("payPasswordSet", true);
        return data;
    }

    /* ---------------- 供订单模块调用 ---------------- */

    /**
     * 付款前的支付密码校验
     *
     * 没设置过密码的先引导去钱包设置；设置过的必须输入正确，否则不允许扣款。
     */
    public void verifyPayPassword(String userId, String input) {
        Wallet wallet = getOrCreate(userId);
        String saved = wallet.getPayPassword();
        if (saved == null || saved.isBlank()) {
            throw new BusinessException("请先在钱包设置支付密码");
        }
        String pwd = text(input);
        if (pwd.isEmpty()) {
            throw new BusinessException("请输入支付密码");
        }
        if (!pwd.equals(saved)) {
            throw new BusinessException("支付密码不正确");
        }
    }

    /**
     * 订单付款扣款，余额不足直接抛业务异常，由订单事务整体回滚
     */
    @Transactional
    public void deductForOrder(String userId, BigDecimal amount, String orderId, String remark) {
        BigDecimal value = scale(nz(amount));
        Wallet wallet = lockWallet(userId);
        BigDecimal balance = nz(wallet.getBalance());
        if (balance.compareTo(value) < 0) {
            throw new BusinessException("钱包余额不足（当前 " + money(balance) + " 元），请先充值再支付");
        }
        if (walletMapper.deductBalance(userId, value) == 0) {
            throw new BusinessException("钱包余额不足，请刷新后重试");
        }
        writeBill(userId, "出账", value, balance.subtract(value), "ORDER", orderId, remark);
    }

    /**
     * 订单取消退款：钱原路退回买家钱包
     */
    @Transactional
    public void refundOrder(String userId, BigDecimal amount, String orderId, String remark) {
        BigDecimal value = scale(nz(amount));
        Wallet wallet = lockWallet(userId);
        BigDecimal after = nz(wallet.getBalance()).add(value);
        walletMapper.addBalance(userId, value);
        writeBill(userId, "入账", value, after, "REFUND", orderId, remark);
    }

    /**
     * 确认收货后货款进卖家钱包
     */
    @Transactional
    public void creditOrder(String sellerId, BigDecimal amount, String orderId, String remark) {
        BigDecimal value = scale(nz(amount));
        Wallet wallet = lockWallet(sellerId);
        BigDecimal after = nz(wallet.getBalance()).add(value);
        walletMapper.addBalance(sellerId, value);
        writeBill(sellerId, "入账", value, after, "ORDER", orderId, remark);
    }

    /* ---------------- 供融资模块调用 ---------------- */

    /**
     * 融资放款：农户钱包入账 + 写一条 LOAN 入账流水
     */
    @Transactional
    public void creditLoan(String farmerId, BigDecimal amount, String applyId, String remark) {
        BigDecimal value = scale(nz(amount));
        Wallet wallet = lockWallet(farmerId);
        BigDecimal after = nz(wallet.getBalance()).add(value);
        walletMapper.addBalance(farmerId, value);
        writeBill(farmerId, "入账", value, after, "LOAN", applyId, remark);
    }

    /**
     * 融资放款：资金方钱包扣款 + 写一条 LOAN 出账流水，余额不足抛业务异常
     */
    @Transactional
    public void deductForLoan(String funderId, BigDecimal amount, String applyId, String remark) {
        BigDecimal value = scale(nz(amount));
        Wallet wallet = lockWallet(funderId);
        BigDecimal balance = nz(wallet.getBalance());
        if (balance.compareTo(value) < 0) {
            throw new BusinessException("钱包余额不足（当前 " + money(balance) + " 元），请先充值再放款");
        }
        if (walletMapper.deductBalance(funderId, value) == 0) {
            throw new BusinessException("钱包余额不足，请刷新后重试");
        }
        writeBill(funderId, "出账", value, balance.subtract(value), "LOAN", applyId, remark);
    }

    /**
     * 融资还款：农户钱包扣款 + 写一条 REPAY 出账流水，余额不足抛业务异常
     */
    @Transactional
    public void deductForRepay(String farmerId, BigDecimal amount, String applyId, String remark) {
        BigDecimal value = scale(nz(amount));
        Wallet wallet = lockWallet(farmerId);
        BigDecimal balance = nz(wallet.getBalance());
        if (balance.compareTo(value) < 0) {
            throw new BusinessException("钱包余额不足（当前 " + money(balance) + " 元），请先充值再还款");
        }
        if (walletMapper.deductBalance(farmerId, value) == 0) {
            throw new BusinessException("钱包余额不足，请刷新后重试");
        }
        writeBill(farmerId, "出账", value, balance.subtract(value), "REPAY", applyId, remark);
    }

    /**
     * 融资还款到账：资金方钱包入账 + 写一条 REPAY 入账流水
     */
    @Transactional
    public void creditRepay(String lenderId, BigDecimal amount, String applyId, String remark) {
        BigDecimal value = scale(nz(amount));
        Wallet wallet = lockWallet(lenderId);
        BigDecimal after = nz(wallet.getBalance()).add(value);
        walletMapper.addBalance(lenderId, value);
        writeBill(lenderId, "入账", value, after, "REPAY", applyId, remark);
    }

    /**
     * 当前余额，付款成功后回给前端做提示
     */
    public BigDecimal balanceOf(String userId) {
        Wallet wallet = getOrCreate(userId);
        return scale(nz(wallet.getBalance()));
    }

    /* ---------------- 内部 ---------------- */

    private Wallet getOrCreate(String userId) {
        Wallet wallet = walletMapper.selectByUserId(userId);
        if (wallet != null) {
            return wallet;
        }
        createWallet(userId);
        Wallet created = walletMapper.selectByUserId(userId);
        if (created == null) {
            throw new BusinessException("钱包创建失败，请稍后重试");
        }
        return created;
    }

    /**
     * 余额变动前的加锁读取；钱包不存在时先建再锁
     */
    private Wallet lockWallet(String userId) {
        Wallet wallet = walletMapper.selectForUpdate(userId);
        if (wallet != null) {
            return wallet;
        }
        createWallet(userId);
        Wallet created = walletMapper.selectForUpdate(userId);
        if (created == null) {
            throw new BusinessException("钱包创建失败，请稍后重试");
        }
        return created;
    }

    /**
     * 首次访问建钱包；并发下可能撞唯一索引，撞了说明另一个请求已经建好，忽略即可
     */
    private void createWallet(String userId) {
        LocalDateTime now = LocalDateTime.now();
        Wallet wallet = new Wallet();
        wallet.setId(IdUtil.next("W"));
        wallet.setUserId(userId);
        wallet.setBalance(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        wallet.setFrozenAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        wallet.setPayPassword(null);
        wallet.setCreatedAt(now);
        wallet.setUpdatedAt(now);
        try {
            walletMapper.insert(wallet);
        } catch (DuplicateKeyException ignored) {
            // 另一个请求已经创建，直接沿用
        }
    }

    private void writeBill(String userId, String tradeType, BigDecimal amount, BigDecimal balanceAfter,
                           String bizType, String relatedId, String remark) {
        Bill bill = new Bill();
        bill.setId(IdUtil.next("B"));
        bill.setUserId(userId);
        bill.setTradeType(tradeType);
        bill.setAmount(scale(amount));
        bill.setBalanceAfter(scale(balanceAfter));
        bill.setBizType(bizType);
        bill.setRelatedId(relatedId == null || relatedId.isBlank() ? null : relatedId);
        bill.setRemark(cut(remark, 100));
        bill.setCreatedAt(LocalDateTime.now());
        billMapper.insert(bill);
    }

    private Map<String, Object> toItem(Bill b) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", b.getId());
        item.put("tradeType", b.getTradeType());
        item.put("in", "入账".equals(b.getTradeType()));
        item.put("amount", scale(nz(b.getAmount())));
        item.put("balanceAfter", scale(nz(b.getBalanceAfter())));
        item.put("bizType", b.getBizType());
        item.put("typeLabel", typeLabel(b.getBizType(), b.getTradeType()));
        item.put("relatedId", b.getRelatedId());
        item.put("remark", b.getRemark() == null ? "" : b.getRemark());
        item.put("createdAt", b.getCreatedAt() == null ? "" : b.getCreatedAt().format(DT));
        return item;
    }

    private String typeLabel(String bizType, String tradeType) {
        if (bizType == null) {
            return "其他";
        }
        switch (bizType) {
            case "ORDER":
                return "出账".equals(tradeType) ? "下单付款" : "卖货收款";
            case "REFUND":
                return "订单退款";
            case "LOAN":
                return "融资放款";
            case "REPAY":
                return "融资还款";
            case "RECHARGE":
                return "充值";
            case "WITHDRAW":
                return "提现";
            default:
                return bizType;
        }
    }

    private Map<String, Object> changeResult(BigDecimal balance, BigDecimal amount, String message) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("balance", scale(balance));
        data.put("amount", scale(amount));
        data.put("message", message);
        return data;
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

    private BigDecimal parseAmount(Object raw, String label) {
        String value = text(raw);
        if (value.isEmpty()) {
            throw new BusinessException("请输入" + label);
        }
        BigDecimal amount;
        try {
            amount = new BigDecimal(value);
        } catch (NumberFormatException e) {
            throw new BusinessException(label + "必须是数字");
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(label + "必须大于 0");
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new BusinessException(label + "最多两位小数");
        }
        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    private LocalDate parseDate(String raw, String label) {
        String value = text(raw);
        if (value.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(value);
        } catch (Exception e) {
            throw new BusinessException(label + "格式不正确，应为 2026-11-15");
        }
    }

    private BigDecimal toDecimal(Object raw) {
        if (raw == null) {
            return BigDecimal.ZERO;
        }
        if (raw instanceof BigDecimal) {
            return (BigDecimal) raw;
        }
        try {
            return new BigDecimal(String.valueOf(raw));
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    private BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private BigDecimal scale(BigDecimal value) {
        return nz(value).setScale(2, RoundingMode.HALF_UP);
    }

    private String money(BigDecimal value) {
        return scale(value).toPlainString();
    }

    private String cut(String text, int max) {
        if (text == null) {
            return null;
        }
        String value = text.trim();
        if (value.isEmpty()) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }

    private String text(Object raw) {
        return raw == null ? "" : String.valueOf(raw).trim();
    }
}
