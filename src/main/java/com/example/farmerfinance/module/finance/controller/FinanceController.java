package com.example.farmerfinance.module.finance.controller;

import com.example.farmerfinance.common.result.Result;
import com.example.farmerfinance.module.finance.service.FinanceService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 融资接口
 *
 * 资金方：审核融资申请、放款；首次进入选择自己代理的银行。
 */
@RestController
@RequestMapping("/api/finance")
public class FinanceController {

    private final FinanceService financeService;

    public FinanceController(FinanceService financeService) {
        this.financeService = financeService;
    }

    /**
     * 银行列表，供选择代理银行
     */
    @GetMapping("/banks")
    public Result<Object> banks(@RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(financeService.listBanks(userId));
    }

    /**
     * 当前资金方代理的银行（bound=false 表示还没选，前端弹窗）
     */
    @GetMapping("/agency")
    public Result<Map<String, Object>> myAgency(@RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(financeService.myAgency(userId));
    }

    /**
     * 绑定 / 选择代理银行，body: { bankId }
     */
    @PostMapping("/agency")
    public Result<Map<String, Object>> bindBank(@RequestBody(required = false) Map<String, Object> body,
                                                @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok("已绑定银行", financeService.bindBank(userId, body));
    }

    /**
     * 农户提交融资申请，body: { amount, termMonths, repayType, purpose }
     */
    @PostMapping("/apply")
    public Result<Map<String, Object>> apply(@RequestBody(required = false) Map<String, Object> body,
                                             @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok("申请已提交", financeService.apply(userId, body));
    }

    /**
     * 农户「我的申请」列表，params: { auditStatus?, keyword? }
     */
    @GetMapping("/my")
    public Result<Object> mine(@RequestParam(value = "auditStatus", required = false) Integer auditStatus,
                               @RequestParam(value = "keyword", required = false) String keyword,
                               @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(financeService.listMine(userId, auditStatus, keyword));
    }

    /**
     * 农户「我的申请」统计
     */
    @GetMapping("/my/stats")
    public Result<Map<String, Object>> mineStats(@RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(financeService.mineStats(userId));
    }

    /**
     * 农户「我的申请」详情（单条，带材料列表）
     */
    @GetMapping("/my/{id}")
    public Result<Map<String, Object>> myDetail(@PathVariable("id") String id,
                                                @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(financeService.myDetail(userId, id));
    }

    /**
     * 审核列表，params: { auditStatus?, keyword? }
     */
    @GetMapping("/audit")
    public Result<Object> list(@RequestParam(value = "auditStatus", required = false) Integer auditStatus,
                               @RequestParam(value = "keyword", required = false) String keyword,
                               @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(financeService.listForAudit(userId, auditStatus, keyword));
    }

    /**
     * 工作台统计
     */
    @GetMapping("/audit/stats")
    public Result<Map<String, Object>> stats(@RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(financeService.stats(userId));
    }

    /**
     * 融资详情（单条）
     */
    @GetMapping("/audit/{id}")
    public Result<Map<String, Object>> detail(@PathVariable("id") String id,
                                              @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(financeService.detail(userId, id));
    }

    /**
     * 审核，body: { auditStatus: 1通过/2驳回, auditOpinion }
     */
    @PutMapping("/audit/{id}/audit")
    public Result<Map<String, Object>> audit(@PathVariable("id") String id,
                                             @RequestBody(required = false) Map<String, Object> body,
                                             @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok("审核完成", financeService.audit(userId, id, body));
    }

    /**
     * 放款
     */
    @PutMapping("/audit/{id}/lend")
    public Result<Map<String, Object>> lend(@PathVariable("id") String id,
                                            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok("放款成功", financeService.lend(userId, id));
    }

    /**
     * 还款：农户归还本金，支持部分还款，body: { amount, payPassword }
     * amount 省略时按剩余全额一次性还清
     */
    @PutMapping("/my/{id}/repay")
    public Result<Map<String, Object>> repay(@PathVariable("id") String id,
                                             @RequestBody(required = false) Map<String, Object> body,
                                             @RequestHeader(value = "X-User-Id", required = false) String userId) {
        Object pwd = body == null ? null : body.get("payPassword");
        Object amount = body == null ? null : body.get("amount");
        Map<String, Object> data = financeService.repay(userId, id,
                pwd == null ? "" : String.valueOf(pwd), amount);
        String message = Boolean.TRUE.equals(data.get("settled"))
                ? "还款成功，该笔融资已结清"
                : "还款成功，剩余应还 " + data.get("remainingAmount") + " 元";
        return Result.ok(message, data);
    }
}
