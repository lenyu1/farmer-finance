package com.example.farmerfinance.module.wallet.controller;

import com.example.farmerfinance.common.result.Result;
import com.example.farmerfinance.module.wallet.service.WalletService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 钱包接口
 *
 * 全部要求登录：余额、流水都是个人信息，未登录一律 400 提示重新登录。
 */
@RestController
@RequestMapping("/api/wallet")
public class WalletController {

    private final WalletService walletService;

    public WalletController(WalletService walletService) {
        this.walletService = walletService;
    }

    /**
     * 钱包概览：余额、冻结、本月收支、累计、待结算
     *
     * @param hideRecharge "true" 表示「不查看充值」：本月入账 / 累计入账都不含充值金额
     */
    @GetMapping
    public Result<Map<String, Object>> overview(
            @RequestParam(value = "hideRecharge", required = false) String hideRecharge,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(walletService.overview(userId, flag(hideRecharge)));
    }

    /**
     * 流水分页
     *
     * @param tradeType    入账 / 出账，空表示全部
     * @param bizType      ORDER / REFUND / LOAN / REPAY / RECHARGE / WITHDRAW，空表示全部
     * @param hideRecharge "true" 表示明细里过滤掉充值记录
     */
    @GetMapping("/bills")
    public Result<Map<String, Object>> bills(
            @RequestParam(value = "tradeType", required = false) String tradeType,
            @RequestParam(value = "bizType", required = false) String bizType,
            @RequestParam(value = "startDate", required = false) String startDate,
            @RequestParam(value = "endDate", required = false) String endDate,
            @RequestParam(value = "hideRecharge", required = false) String hideRecharge,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(walletService.bills(userId, tradeType, bizType, startDate, endDate,
                page, size, flag(hideRecharge)));
    }

    /**
     * 近 N 个月收支汇总
     */
    @GetMapping("/monthly")
    public Result<Map<String, Object>> monthly(
            @RequestParam(value = "months", required = false) Integer months,
            @RequestParam(value = "hideRecharge", required = false) String hideRecharge,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(walletService.monthly(userId, months, flag(hideRecharge)));
    }

    /**
     * 充值（模拟），入参 { amount }
     */
    @PostMapping("/recharge")
    public Result<Map<String, Object>> recharge(
            @RequestBody(required = false) Map<String, Object> body,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok("充值成功", walletService.recharge(userId, body));
    }

    /**
     * 提现，入参 { amount, payPassword }
     */
    @PostMapping("/withdraw")
    public Result<Map<String, Object>> withdraw(
            @RequestBody(required = false) Map<String, Object> body,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok("提现申请已提交", walletService.withdraw(userId, body));
    }

    /**
     * 设置 / 修改支付密码，入参 { oldPassword, newPassword }
     */
    @PutMapping("/pay-password")
    public Result<Map<String, Object>> payPassword(
            @RequestBody(required = false) Map<String, Object> body,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok("支付密码已设置", walletService.setPayPassword(userId, body));
    }

    /**
     * 开关类参数按字符串收，避免传入非法值时爆 500，认不出来就当 false（默认口径：包含充值）
     */
    private boolean flag(String raw) {
        if (raw == null) {
            return false;
        }
        String value = raw.trim().toLowerCase();
        return "true".equals(value) || "1".equals(value) || "yes".equals(value) || "on".equals(value);
    }
}
