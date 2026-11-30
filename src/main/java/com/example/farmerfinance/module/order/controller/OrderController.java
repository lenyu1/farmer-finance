package com.example.farmerfinance.module.order.controller;

import com.example.farmerfinance.common.result.Result;
import com.example.farmerfinance.module.order.service.OrderService;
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
 * 订单接口
 *
 * 鉴权走 X-User-Id 请求头；买/卖权限在 Service 里按订单归属判断，
 * 这里只负责收参和返回，不重复写业务规则。
 */
@RestController
@RequestMapping("/api/order")
public class OrderController {

    private final OrderService orderService;

    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    /**
     * 结算下单：一单一商品，购物车多件会拆成多笔订单
     * 入参：{ items: [{ productId, count, cartId? }], receiverName, receiverPhone, address, remark, keepCart? }
     *
     * keepCart = true 时不清购物车里已下单的行（购物车页的「下单后保留购物车」开关）
     */
    @PostMapping
    public Result<Map<String, Object>> create(
            @RequestBody(required = false) Map<String, Object> body,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok("下单成功", orderService.create(userId, body));
    }

    /**
     * 订单列表
     *
     * @param side      buy=我买到的（默认），sell=我卖出的
     * @param status    0待付款/1待发货/2待收货/3已完成/4已取消，空为全部
     * @param startDate 下单日期起，yyyy-MM-dd
     * @param endDate   下单日期止，yyyy-MM-dd（含当天）
     */
    @GetMapping
    public Result<Map<String, Object>> list(
            @RequestParam(value = "side", required = false) String side,
            @RequestParam(value = "status", required = false) Integer status,
            @RequestParam(value = "startDate", required = false) String startDate,
            @RequestParam(value = "endDate", required = false) String endDate,
            @RequestParam(value = "page", required = false) Integer page,
            @RequestParam(value = "size", required = false) Integer size,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(orderService.list(userId, side, status, startDate, endDate, page, size));
    }

    /**
     * 买卖两边的状态计数，首页「我的交易」用
     */
    @GetMapping("/counts")
    public Result<Map<String, Object>> counts(
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(orderService.counts(userId));
    }

    /**
     * 订单详情，带状态时间线
     */
    @GetMapping("/{id}")
    public Result<Map<String, Object>> detail(
            @PathVariable("id") String id,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok(orderService.detail(userId, id));
    }

    /**
     * 买家付款
     * 入参：{ payPassword } 钱包支付密码，未设置密码会提示先去钱包设置
     */
    @PutMapping("/{id}/pay")
    public Result<Map<String, Object>> pay(
            @PathVariable("id") String id,
            @RequestBody(required = false) Map<String, Object> body,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        String payPassword = body == null || body.get("payPassword") == null
                ? null
                : String.valueOf(body.get("payPassword"));
        return Result.ok("付款成功", orderService.pay(userId, id, payPassword));
    }

    /**
     * 买家取消订单，库存回滚
     */
    @PutMapping("/{id}/cancel")
    public Result<Map<String, Object>> cancel(
            @PathVariable("id") String id,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok("订单已取消", orderService.cancel(userId, id));
    }

    /**
     * 卖家发货
     */
    @PutMapping("/{id}/ship")
    public Result<Map<String, Object>> ship(
            @PathVariable("id") String id,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok("已标记发货", orderService.ship(userId, id));
    }

    /**
     * 买家确认收货，订单完成
     */
    @PutMapping("/{id}/confirm")
    public Result<Map<String, Object>> confirm(
            @PathVariable("id") String id,
            @RequestHeader(value = "X-User-Id", required = false) String userId) {
        return Result.ok("已确认收货", orderService.confirm(userId, id));
    }
}
