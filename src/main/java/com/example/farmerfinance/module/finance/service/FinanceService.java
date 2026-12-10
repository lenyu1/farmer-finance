package com.example.farmerfinance.module.finance.service;

import com.example.farmerfinance.common.exception.BusinessException;
import com.example.farmerfinance.common.util.FileUtil;
import com.example.farmerfinance.common.util.IdUtil;
import com.example.farmerfinance.module.finance.entity.Bank;
import com.example.farmerfinance.module.finance.entity.BankAgency;
import com.example.farmerfinance.module.finance.entity.FinanceApply;
import com.example.farmerfinance.module.finance.entity.FinanceMaterial;
import com.example.farmerfinance.module.finance.entity.FinanceRecord;
import com.example.farmerfinance.module.finance.entity.FinanceRepay;
import com.example.farmerfinance.module.finance.mapper.BankAgencyMapper;
import com.example.farmerfinance.module.finance.mapper.BankMapper;
import com.example.farmerfinance.module.finance.mapper.FinanceApplyMapper;
import com.example.farmerfinance.module.finance.mapper.FinanceMaterialMapper;
import com.example.farmerfinance.module.finance.mapper.FinanceRecordMapper;
import com.example.farmerfinance.module.finance.mapper.FinanceRepayMapper;
import com.example.farmerfinance.module.user.entity.User;
import com.example.farmerfinance.module.user.mapper.UserMapper;
import com.example.farmerfinance.module.wallet.service.WalletService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 融资业务：资金方审核融资申请、放款；银行代理关系
 *
 * 流程：农户提交申请(0待审核) → 资金方审核通过(1已通过) 或 驳回(2)
 *       → 资金方对已通过的申请放款(3已放款)，并留一条放款记录。
 */
@Service
public class FinanceService {

    /** 还款方式白名单，与数据库 finance_apply.repay_type 一致 */
    private static final Set<String> REPAY_TYPES = Set.of("等额本息", "到期还本", "按季付息");

    /**
     * 单笔申请金额上限。
     * 数据库字段是 decimal(12,2)，上限 9999999999.99；
     * 这里取其十分之一作为业务兜底，避免超出字段精度时抛 SQL 异常变成 500。
     */
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("999999999.99");

    /** 列表一次返回上限 */
    private static final int LIMIT = 200;

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /** 上传根目录，取自 app.upload-path，提交时把材料从 tmp 移到 finance_resources */
    @Value("${app.upload-path}")
    private String uploadRoot;

    private final FinanceApplyMapper applyMapper;
    private final FinanceRecordMapper recordMapper;
    private final FinanceRepayMapper repayMapper;
    private final FinanceMaterialMapper materialMapper;
    private final BankMapper bankMapper;
    private final BankAgencyMapper agencyMapper;
    private final UserMapper userMapper;
    private final WalletService walletService;

    public FinanceService(FinanceApplyMapper applyMapper,
                          FinanceRecordMapper recordMapper,
                          FinanceRepayMapper repayMapper,
                          FinanceMaterialMapper materialMapper,
                          BankMapper bankMapper,
                          BankAgencyMapper agencyMapper,
                          UserMapper userMapper,
                          WalletService walletService) {
        this.applyMapper = applyMapper;
        this.recordMapper = recordMapper;
        this.repayMapper = repayMapper;
        this.materialMapper = materialMapper;
        this.bankMapper = bankMapper;
        this.agencyMapper = agencyMapper;
        this.userMapper = userMapper;
        this.walletService = walletService;
    }

    /* ---------------- 银行与代理 ---------------- */

    /**
     * 全部银行，供资金方选择代理银行、农户申请时选择意向银行
     */
    public List<Map<String, Object>> listBanks(String userId) {
        requireUser(userId);
        List<Bank> banks = bankMapper.selectAll();
        List<Map<String, Object>> result = new ArrayList<>(banks.size());
        for (Bank b : banks) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", b.getId());
            item.put("bankName", b.getBankName());
            result.add(item);
        }
        return result;
    }

    /**
     * 当前资金方代理的银行；为空表示还没选过（前端据此弹窗）
     */
    public Map<String, Object> myAgency(String userId) {
        User me = requireFunder(userId);
        List<BankAgency> list = agencyMapper.selectByAgentId(me.getId());
        if (list.isEmpty()) {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("bound", false);
            return data;
        }
        BankAgency agency = list.get(0);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("bound", true);
        data.put("bankId", agency.getBankId());
        data.put("bankName", agency.getBankName());
        return data;
    }

    /**
     * 资金方绑定 / 选择自己代理的银行
     */
    @Transactional
    public Map<String, Object> bindBank(String userId, Map<String, Object> body) {
        User me = requireFunder(userId);
        String bankId = text(body == null ? null : body.get("bankId"));
        if (bankId.isEmpty()) {
            throw new BusinessException("请选择银行");
        }
        Bank bank = bankMapper.selectById(bankId);
        if (bank == null) {
            throw new BusinessException("银行不存在");
        }
        // 已有代理关系则先清掉，保证一个资金方只代理一家银行
        List<BankAgency> existed = agencyMapper.selectByAgentId(me.getId());
        if (!existed.isEmpty()) {
            throw new BusinessException("你已代理 " + existed.get(0).getBankName() + "，如需更换请联系管理员");
        }

        BankAgency agency = new BankAgency();
        agency.setId(IdUtil.next("BA"));
        agency.setAgentId(me.getId());
        agency.setBankId(bankId);
        agency.setCreatedAt(LocalDateTime.now());
        agencyMapper.insert(agency);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("bound", true);
        data.put("bankId", bank.getId());
        data.put("bankName", bank.getBankName());
        return data;
    }

    /* ---------------- 农户：申请融资与我的申请 ---------------- */

    /**
     * 农户提交融资申请：金额 / 期限 / 还款方式 / 用途
     */
    @Transactional
    public Map<String, Object> apply(String userId, Map<String, Object> body) {
        User me = requireFarmer(userId);
        if (body == null) {
            throw new BusinessException("请求参数不能为空");
        }

        BigDecimal amount = parseAmount(body.get("amount"));
        Integer termMonths = parseTermMonths(body.get("termMonths"));
        String repayType = text(body.get("repayType"));
        if (!REPAY_TYPES.contains(repayType)) {
            throw new BusinessException("请选择还款方式");
        }
        String purpose = text(body.get("purpose"));
        if (purpose.isEmpty()) {
            throw new BusinessException("请填写申请用途");
        }
        if (purpose.length() > 200) {
            throw new BusinessException("申请用途不超过 200 字");
        }

        String bankId = text(body.get("bankId"));
        Bank bank = null;
        if (!bankId.isEmpty()) {
            bank = bankMapper.selectById(bankId);
            if (bank == null) {
                throw new BusinessException("所选银行不存在");
            }
        }

        LocalDateTime now = LocalDateTime.now();
        FinanceApply apply = new FinanceApply();
        apply.setId(IdUtil.next("FA"));
        apply.setApplyNo(IdUtil.next("FIN"));
        apply.setUserId(me.getId());
        apply.setPurpose(purpose);
        apply.setAmount(amount);
        apply.setTermMonths(termMonths);
        apply.setRepayType(repayType);
        apply.setBankId(bank == null ? null : bank.getId());
        apply.setAuditStatus(0);
        apply.setCreatedAt(now);
        apply.setUpdatedAt(now);
        applyMapper.insert(apply);
        saveMaterials(apply.getId(), me.getId(), body.get("materials"));

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", apply.getId());
        data.put("applyNo", apply.getApplyNo());
        data.put("auditStatusText", "待审核");
        return data;
    }

    /**
     * 农户「我的申请」列表：状态筛选 + 单号搜索
     */
    public List<Map<String, Object>> listMine(String userId, Integer auditStatus, String keyword) {
        requireFarmer(userId);
        if (auditStatus != null && (auditStatus != 0 && auditStatus != 2 && auditStatus != 3)) {
            throw new BusinessException("筛选状态不合法");
        }
        String kw = text(keyword);
        if (kw.length() > 30) {
            throw new BusinessException("搜索关键词最多 30 个字");
        }

        List<FinanceApply> list = applyMapper.selectByUserId(
                userId.trim(), auditStatus, kw.isEmpty() ? null : kw, LIMIT);
        List<Map<String, Object>> result = new ArrayList<>(list.size());
        for (FinanceApply a : list) {
            result.add(toItem(a));
        }
        return result;
    }

    /**
     * 农户「我的申请」统计：全部 / 审核中 / 已放款 / 已驳回
     */
    public Map<String, Object> mineStats(String userId) {
        requireFarmer(userId);
        int total = 0;
        int pending = 0; // 0待审核 + 1已通过
        int lent = 0;    // 3已放款
        int rejected = 0; // 2已驳回
        for (Map<String, Object> row : applyMapper.countByUser(userId.trim())) {
            int status = toInt(row.get("status"));
            int cnt = toInt(row.get("cnt"));
            total += cnt;
            if (status == 0 || status == 1) {
                pending += cnt;
            } else if (status == 3) {
                lent += cnt;
            } else if (status == 2) {
                rejected += cnt;
            }
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("total", total);
        data.put("pending", pending);
        data.put("lent", lent);
        data.put("rejected", rejected);
        return data;
    }

    /* ---------------- 融资审核与放款 ---------------- */

    /**
     * 资金方审核列表：只显示自己代理银行的申请，auditStatus 为空查全部
     */
    public List<Map<String, Object>> listForAudit(String userId, Integer auditStatus, String keyword) {
        String bankId = requireFunderBank(userId);
        if (auditStatus != null && (auditStatus < 0 || auditStatus > 4)) {
            throw new BusinessException("审核状态不合法");
        }
        String kw = text(keyword);
        if (kw.length() > 30) {
            throw new BusinessException("搜索关键词最多 30 个字");
        }

        List<FinanceApply> list = applyMapper.selectForAudit(auditStatus, kw.isEmpty() ? null : kw, bankId, LIMIT);
        List<Map<String, Object>> result = new ArrayList<>(list.size());
        for (FinanceApply a : list) {
            result.add(toItem(a));
        }
        return result;
    }

    /**
     * 融资详情：只查单条（须属于自己代理的银行）
     */
    public Map<String, Object> detail(String userId, String id) {
        String bankId = requireFunderBank(userId);
        FinanceApply a = requireApply(id);
        if (!bankId.equals(a.getBankId())) {
            throw new BusinessException("无权查看其他银行的申请");
        }
        Map<String, Object> data = toItem(a);
        data.put("purpose", a.getPurpose() == null ? "" : a.getPurpose());
        data.put("auditOpinion", a.getAuditOpinion() == null ? "" : a.getAuditOpinion());
        data.put("applyNo", a.getApplyNo());
        data.put("materials", materialsOf(a.getId()));
        data.put("repays", repayItemsOf(a.getId()));
        return data;
    }

    /**
     * 农户「我的申请」详情：只允许看自己名下的申请，带材料列表
     */
    public Map<String, Object> myDetail(String userId, String id) {
        User me = requireFarmer(userId);
        FinanceApply a = requireApply(id);
        if (!me.getId().equals(a.getUserId())) {
            throw new BusinessException("无权查看他人的申请");
        }
        Map<String, Object> data = toItem(a);
        data.put("materials", materialsOf(a.getId()));
        data.put("repays", repayItemsOf(a.getId()));
        return data;
    }

    /**
     * 审核：通过(1) / 驳回(2)，只能操作自己代理银行的申请
     */
    @Transactional
    public Map<String, Object> audit(String userId, String id, Map<String, Object> body) {
        String bankId = requireFunderBank(userId);
        FinanceApply a = requireApply(id);
        if (!bankId.equals(a.getBankId())) {
            throw new BusinessException("无权审核其他银行的申请");
        }
        if (a.getAuditStatus() == null || a.getAuditStatus() != 0) {
            throw new BusinessException("该申请已审核，不能重复操作");
        }

        Integer status = asInt(body == null ? null : body.get("auditStatus"));
        if (status == null || (status != 1 && status != 2)) {
            throw new BusinessException("审核结果不合法");
        }
        String opinion = text(body == null ? null : body.get("auditOpinion"));
        if (status == 2 && opinion.isEmpty()) {
            throw new BusinessException("驳回时请填写审核意见");
        }

        applyMapper.updateAudit(a.getId(), status, opinion.isEmpty() ? null : opinion, LocalDateTime.now());

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", a.getId());
        data.put("auditStatus", status);
        data.put("auditStatusText", status == 1 ? "已通过" : "已驳回");
        return data;
    }

    /**
     * 放款：只对「已通过(1)」的申请放款，状态推进到 3，留一条放款记录；只能操作自己代理银行的申请
     */
    @Transactional
    public Map<String, Object> lend(String userId, String id) {
        User me = requireFunder(userId);
        String bankId = requireFunderBank(userId);
        FinanceApply a = requireApply(id);
        if (!bankId.equals(a.getBankId())) {
            throw new BusinessException("无权对其他银行的申请放款");
        }
        if (a.getAuditStatus() == null || a.getAuditStatus() != 1) {
            throw new BusinessException("只有审核通过的申请才能放款");
        }
        BigDecimal amount = nz(a.getApprovedAmount()).compareTo(BigDecimal.ZERO) > 0
                ? a.getApprovedAmount() : a.getAmount();

        LocalDateTime now = LocalDateTime.now();
        // 应还日期 = 放款日 + 融资期限；plusMonths 遇到月末会自动取当月最后一天
        LocalDate dueDate = now.toLocalDate().plusMonths(a.getTermMonths() == null ? 1 : a.getTermMonths());

        applyMapper.updateLend(a.getId(), me.getId(), amount, dueDate, now);

        FinanceRecord record = new FinanceRecord();
        record.setId(IdUtil.next("FR"));
        record.setApplyId(a.getId());
        record.setInvestorId(me.getId());
        record.setAmount(amount);
        record.setIsAgree("是");
        record.setLendTime(LocalDateTime.now());
        record.setRepayAmount(BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
        record.setRepayStatus(0);
        record.setCreatedAt(LocalDateTime.now());
        record.setRemark("融资放款");
        recordMapper.insert(record);

        // 联动钱包：资金方扣款、农户入账，各写一条 LOAN 流水
        walletService.deductForLoan(me.getId(), amount, a.getApplyNo(), "融资放款");
        walletService.creditLoan(a.getUserId(), amount, a.getApplyNo(), "融资到账");

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", a.getId());
        data.put("auditStatus", 3);
        data.put("auditStatusText", "已放款");
        data.put("amount", scale(amount));
        return data;
    }

    /**
     * 还款（兼容旧调用）：不传金额时一次性还清剩余本金
     */
    @Transactional
    public Map<String, Object> repay(String userId, String id, String payPassword) {
        return repay(userId, id, payPassword, null);
    }

    /**
     * 还款：农户对「已放款(3)」的申请还款，金额可自定义（支持部分还款）
     *
     * 规则：
     *  1) 本次金额必须大于 0，且不超过「放款金额 - 已还金额」；
     *  2) 累计已还永远不会超过放款金额，由 SQL 条件更新兜底；
     *  3) 早于应还日期为提前还款(0)、当天为按期(1)、晚于为逾期(2)；
     *  4) 剩余还清时申请状态推进到 4，并在放款记录写入结清时间。
     *
     * 资金流向：农户钱包扣款 → 放款资金方钱包入账，双方各写一条 REPAY 流水。
     *
     * @param amountRaw    本次还款金额，为空时默认为剩余全额
     * @param payPassword  钱包支付密码，未设置时会提示先到钱包设置
     */
    @Transactional
    public Map<String, Object> repay(String userId, String id, String payPassword, Object amountRaw) {
        User me = requireFarmer(userId);
        FinanceApply a = requireApply(id);
        if (!me.getId().equals(a.getUserId())) {
            throw new BusinessException("只能归还自己的融资");
        }
        if (a.getAuditStatus() == null || a.getAuditStatus() != 3) {
            throw new BusinessException("该笔融资不处于已放款状态，无需还款");
        }
        String lenderId = a.getLenderId();
        if (lenderId == null || lenderId.isBlank()) {
            throw new BusinessException("放款方信息缺失，请联系平台处理");
        }

        List<FinanceRecord> records = recordMapper.selectByApplyId(a.getId());
        FinanceRecord record = (records == null || records.isEmpty()) ? null : records.get(0);
        if (record == null) {
            throw new BusinessException("放款记录缺失，请联系平台处理");
        }

        BigDecimal principal = scale(record.getAmount());
        if (principal.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("放款金额异常，请联系平台处理");
        }
        BigDecimal repaid = scale(record.getRepayAmount());
        BigDecimal remaining = principal.subtract(repaid);
        if (remaining.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("该笔融资已还清，无需还款");
        }

        BigDecimal amount = text(amountRaw).isEmpty() ? remaining : parseRepayAmount(amountRaw);
        if (amount.compareTo(remaining) > 0) {
            throw new BusinessException("还款金额不能超过剩余应还 " + money(remaining) + " 元");
        }

        // 支付密码校验放在任何写操作之前，密码不对不产生副作用
        walletService.verifyPayPassword(me.getId(), payPassword);

        LocalDate due = a.getDueDate();
        LocalDate today = LocalDate.now();
        int repayKind = 1;
        int overdueDays = 0;
        if (due != null) {
            long diff = ChronoUnit.DAYS.between(due, today);
            if (diff > 0) {
                repayKind = 2;
                overdueDays = (int) diff;
            } else if (diff == 0) {
                repayKind = 1;
            } else {
                repayKind = 0;
            }
        }

        boolean settled = amount.compareTo(remaining) == 0;
        LocalDateTime now = LocalDateTime.now();

        // 条件更新：累加后不超过放款金额，天然防并发与超还
        int updated = recordMapper.addRepay(a.getId(), amount, settled ? 2 : 1, settled ? now : null);
        if (updated == 0) {
            throw new BusinessException("还款金额不能超过剩余应还，请刷新后重试");
        }

        FinanceRepay detail = new FinanceRepay();
        detail.setId(IdUtil.next("RP"));
        detail.setApplyId(a.getId());
        detail.setRecordId(record.getId());
        detail.setPayerId(me.getId());
        detail.setPayeeId(lenderId);
        detail.setAmount(amount);
        detail.setRepayKind(repayKind);
        detail.setDueDate(due);
        detail.setOverdueDays(overdueDays);
        detail.setPaidAt(now);
        detail.setRemark(detail.getRepayKindText());
        repayMapper.insert(detail);

        String kindText = detail.getRepayKindText();
        walletService.deductForRepay(me.getId(), amount, a.getId(), "融资" + kindText);
        walletService.creditRepay(lenderId, amount, a.getId(), "融资" + kindText + "到账");

        if (settled && applyMapper.markRepaid(a.getId()) == 0) {
            throw new BusinessException("该笔融资已还清或状态已变化，请刷新后重试");
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", a.getId());
        data.put("applyNo", a.getApplyNo());
        data.put("auditStatus", settled ? 4 : 3);
        data.put("auditStatusText", settled ? "已还清" : "已放款");
        data.put("amount", scale(amount));
        data.put("repayKind", repayKind);
        data.put("repayKindText", kindText);
        data.put("paidAmount", scale(repaid.add(amount)));
        data.put("remainingAmount", scale(remaining.subtract(amount)));
        data.put("settled", settled);
        data.put("balance", walletService.balanceOf(me.getId()));
        return data;
    }

    /** 应还本金：优先取放款记录的实放金额，其次核定金额，最后申请金额 */
    private BigDecimal principalOf(FinanceApply a) {
        List<FinanceRecord> records = recordMapper.selectByApplyId(a.getId());
        if (records != null) {
            for (FinanceRecord r : records) {
                if (r.getAmount() != null && r.getAmount().compareTo(BigDecimal.ZERO) > 0) {
                    return scale(r.getAmount());
                }
            }
        }
        if (a.getApprovedAmount() != null && a.getApprovedAmount().compareTo(BigDecimal.ZERO) > 0) {
            return scale(a.getApprovedAmount());
        }
        return scale(nz(a.getAmount()));
    }

    /**
     * 工作台统计：待审核 / 待放款 / 已放款 / 累计放款额（只统计自己代理银行的申请）
     */
    public Map<String, Object> stats(String userId) {
        User me = requireFunder(userId);
        String bankId = requireFunderBank(userId);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("pendingAudit", applyMapper.countByAudit(0, bankId));
        data.put("pendingLend", applyMapper.countByAudit(1, bankId));
        data.put("lent", applyMapper.countByAudit(3, bankId));
        data.put("rejected", applyMapper.countByAudit(2, bankId));
        data.put("totalLent", scale(nz(recordMapper.sumLentAmount(me.getId()))));
        return data;
    }

    /* ---------------- 内部 ---------------- */

    private FinanceApply requireApply(String id) {
        if (id == null || id.isBlank()) {
            throw new BusinessException("申请不存在");
        }
        FinanceApply a = applyMapper.selectById(id.trim());
        if (a == null) {
            throw new BusinessException("申请不存在或已删除");
        }
        return a;
    }

    /** 校验登录 + 账号可用（不限角色） */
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

    /** 校验登录 + 必须是农户 */
    private User requireFarmer(String userId) {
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
        if (!"FARMER".equals(user.getRole())) {
            throw new BusinessException("该功能仅对农户开放");
        }
        return user;
    }

    /** 校验登录 + 必须是资金方 */
    private User requireFunder(String userId) {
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
        if (!"FUNDER".equals(user.getRole())) {
            throw new BusinessException("该功能仅对资金方开放");
        }
        return user;
    }

    /**
     * 当前资金方代理的银行ID；未绑定银行则提示先去选择
     */
    private String requireFunderBank(String userId) {
        User me = requireFunder(userId);
        List<BankAgency> list = agencyMapper.selectByAgentId(me.getId());
        if (list.isEmpty()) {
            throw new BusinessException("请先选择你代理的银行");
        }
        return list.get(0).getBankId();
    }

    private Map<String, Object> toItem(FinanceApply a) {
        Map<String, Object> item = new LinkedHashMap<>();
        item.put("id", a.getId());
        item.put("applyNo", a.getApplyNo());
        item.put("publisherId", a.getUserId() == null ? "" : a.getUserId());
        item.put("amount", scale(nz(a.getAmount())));
        item.put("approvedAmount", a.getApprovedAmount() == null ? null : scale(a.getApprovedAmount()));
        item.put("termMonths", a.getTermMonths());
        item.put("repayType", a.getRepayType());
        item.put("bankId", a.getBankId() == null ? "" : a.getBankId());
        item.put("bankName", a.getBankName() == null ? "" : a.getBankName());
        item.put("auditStatus", a.getAuditStatus());

        // 还款进度：本金优先取核定/放款金额，已还取 finance_record.repay_amount
        BigDecimal principal = a.getApprovedAmount() != null && a.getApprovedAmount().compareTo(BigDecimal.ZERO) > 0
                ? scale(a.getApprovedAmount()) : scale(nz(a.getAmount()));
        BigDecimal repaid = scale(nz(a.getRepayAmount()));
        BigDecimal remaining = principal.subtract(repaid);
        if (remaining.compareTo(BigDecimal.ZERO) < 0) {
            remaining = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }

        LocalDate due = a.getDueDate();
        LocalDate today = LocalDate.now();
        boolean overdue = false;
        int overdueDays = 0;
        int remainDays = 0;
        if (due != null) {
            if (a.getAuditStatus() != null && a.getAuditStatus() == 3) {
                long diff = ChronoUnit.DAYS.between(due, today);
                if (diff > 0) {
                    overdue = true;
                    overdueDays = (int) diff;
                }
            }
            if (!overdue) {
                long left = ChronoUnit.DAYS.between(today, due);
                remainDays = left > 0 ? (int) left : 0;
            }
        }

        item.put("auditStatusText", overdue ? "已逾期" : auditStatusText(a.getAuditStatus()));
        item.put("purpose", a.getPurpose() == null ? "" : a.getPurpose());
        item.put("auditOpinion", a.getAuditOpinion() == null ? "" : a.getAuditOpinion());
        item.put("publisherName", a.getPublisherName() == null ? "平台用户" : a.getPublisherName());
        item.put("createdAt", a.getCreatedAt() == null ? "" : a.getCreatedAt().format(DT));
        item.put("dueDate", due == null ? "" : due.toString());
        item.put("repayAmount", scale(repaid));
        item.put("remainingAmount", scale(remaining));
        item.put("repayStatus", a.getRepayStatus() == null ? 0 : a.getRepayStatus());
        item.put("settledAt", a.getSettledAt() == null ? "" : a.getSettledAt().format(DT));
        item.put("overdue", overdue);
        item.put("overdueDays", overdueDays);
        item.put("remainDays", remainDays);
        return item;
    }

    /** 保存融资材料：入参 materials 形如 [ {name, url}, ... ]，url 为上传接口返回的 /upload/tmp/ 临时路径；
     *  提交时把文件从 tmp 正式移到 finance_resources，再落库，中途放弃提交不会污染正式目录。 */
    private void saveMaterials(String applyId, String userId, Object raw) {
        if (raw == null) {
            return;
        }
        if (!(raw instanceof List)) {
            throw new BusinessException("材料格式不合法");
        }
        List<?> list = (List<?>) raw;
        if (list.size() > 10) {
            throw new BusinessException("材料最多上传 10 个");
        }
        LocalDateTime now = LocalDateTime.now();
        for (Object o : list) {
            if (!(o instanceof Map)) {
                continue;
            }
            Map<?, ?> m = (Map<?, ?>) o;
            String name = text(m.get("name"));
            String url = text(m.get("url"));
            if (name.isEmpty() || url.isEmpty()) {
                continue;
            }
            if (!url.startsWith("/upload/tmp/")) {
                throw new BusinessException("材料路径不合法");
            }

            String finalUrl;
            try {
                finalUrl = FileUtil.promoteDoc(url, userId, uploadRoot);
            } catch (IOException e) {
                throw new BusinessException("材料文件保存失败，请稍后重试");
            }

            FinanceMaterial fm = new FinanceMaterial();
            fm.setId(IdUtil.next("FM"));
            fm.setApplyId(applyId);
            fm.setMaterialName(name.length() > 100 ? name.substring(0, 100) : name);
            fm.setFilePath(finalUrl);
            fm.setCreatedAt(now);
            materialMapper.insert(fm);
        }
    }

    /** 某申请下的材料列表，转成 { id, name, url, createdAt } */
    private List<Map<String, Object>> materialsOf(String applyId) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (FinanceMaterial m : materialMapper.selectByApplyId(applyId)) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", m.getId());
            item.put("name", m.getMaterialName());
            item.put("url", m.getFilePath());
            item.put("createdAt", m.getCreatedAt() == null ? "" : m.getCreatedAt().format(DT));
            result.add(item);
        }
        return result;
    }

    /** 还款明细：按还款时间倒序，供农户/资金方详情展示 */
    private List<Map<String, Object>> repayItemsOf(String applyId) {
        List<Map<String, Object>> result = new ArrayList<>();
        List<FinanceRepay> list = repayMapper.selectByApplyId(applyId);
        if (list == null) {
            return result;
        }
        for (FinanceRepay r : list) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", r.getId());
            item.put("amount", scale(r.getAmount()));
            item.put("repayKind", r.getRepayKind());
            item.put("repayKindText", r.getRepayKindText());
            item.put("dueDate", r.getDueDate() == null ? "" : r.getDueDate().toString());
            item.put("overdueDays", r.getOverdueDays() == null ? 0 : r.getOverdueDays());
            item.put("paidAt", r.getPaidAt() == null ? "" : r.getPaidAt().format(DT));
            item.put("remark", r.getRemark() == null ? "" : r.getRemark());
            result.add(item);
        }
        return result;
    }

    private String auditStatusText(Integer status) {
        if (status == null) {
            return "待审核";
        }
        switch (status) {
            case 1:
                return "已通过";
            case 2:
                return "已驳回";
            case 3:
                return "已放款";
            case 4:
                return "已还清";
            default:
                return "待审核";
        }
    }

    private Integer asInt(Object raw) {
        if (raw == null) {
            return null;
        }
        if (raw instanceof Number) {
            return ((Number) raw).intValue();
        }
        try {
            return Integer.valueOf(String.valueOf(raw).trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String text(Object raw) {
        return raw == null ? "" : String.valueOf(raw).trim();
    }

    /** 解析申请金额，大于 0、最多两位小数 */
    private BigDecimal parseAmount(Object raw) {
        String s = text(raw);
        if (s.isEmpty()) {
            throw new BusinessException("请填写申请金额");
        }
        BigDecimal value;
        try {
            value = new BigDecimal(s);
        } catch (NumberFormatException e) {
            throw new BusinessException("申请金额格式不正确");
        }
        if (value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("申请金额需大于 0");
        }
        if (value.compareTo(MAX_AMOUNT) > 0) {
            throw new BusinessException("单笔申请金额不能超过 999,999,999.99 元");
        }
        if (value.stripTrailingZeros().scale() > 2) {
            throw new BusinessException("申请金额最多两位小数");
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    /** 解析还款金额：大于 0、最多两位小数 */
    private BigDecimal parseRepayAmount(Object raw) {
        String s = text(raw);
        if (s.isEmpty()) {
            throw new BusinessException("请填写还款金额");
        }
        BigDecimal value;
        try {
            value = new BigDecimal(s);
        } catch (NumberFormatException e) {
            throw new BusinessException("还款金额格式不正确");
        }
        if (value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("还款金额需大于 0");
        }
        if (value.stripTrailingZeros().scale() > 2) {
            throw new BusinessException("还款金额最多两位小数");
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    /** 金额转字符串，保留两位小数 */
    private String money(BigDecimal value) {
        return scale(value).toPlainString();
    }

    /** 解析融资期限，正整数、不超过 60 个月 */
    private Integer parseTermMonths(Object raw) {
        Integer v = asInt(raw);
        if (v == null || v <= 0) {
            throw new BusinessException("请选择融资期限");
        }
        if (v > 60) {
            throw new BusinessException("融资期限最长 60 个月");
        }
        return v;
    }

    /** 安全转 int，用于统计结果里的数值 */
    private int toInt(Object raw) {
        if (raw == null) {
            return 0;
        }
        if (raw instanceof Number) {
            return ((Number) raw).intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(raw).trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private BigDecimal scale(BigDecimal value) {
        return nz(value).setScale(2, RoundingMode.HALF_UP);
    }
}
