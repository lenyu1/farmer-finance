package com.example.farmerfinance.module.cart.service;

import com.example.farmerfinance.common.exception.BusinessException;
import com.example.farmerfinance.common.util.IdUtil;
import com.example.farmerfinance.module.cart.entity.Cart;
import com.example.farmerfinance.module.cart.mapper.CartMapper;
import com.example.farmerfinance.module.product.entity.Product;
import com.example.farmerfinance.module.product.mapper.ProductMapper;
import com.example.farmerfinance.module.user.entity.User;
import com.example.farmerfinance.module.user.mapper.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 购物车业务
 *
 * 设计要点：
 * 1. 一个用户对同一件商品只保留一行，重复加入是数量累加（数据库有唯一键兜底）
 * 2. 加入时把 unit 和 unit_price 存成快照，农户后来改价不会悄悄改掉买家已看到的价格，
 *    但列表里会对比现价，价格变了会提示买家
 * 3. 审核未通过、已下架、已售罄的商品不允许加入，已经在车里的标为失效，只能删除
 */
@Service
public class CartService {

    /** 单行数量上限，防止误输入把库存占满 */
    private static final int MAX_COUNT = 9999;

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final CartMapper cartMapper;
    private final ProductMapper productMapper;
    private final UserMapper userMapper;

    public CartService(CartMapper cartMapper,
                       ProductMapper productMapper,
                       UserMapper userMapper) {
        this.cartMapper = cartMapper;
        this.productMapper = productMapper;
        this.userMapper = userMapper;
    }

    /**
     * 加入购物车
     *
     * @param body { productId, count }，count 不传默认 1
     */
    @Transactional
    public Map<String, Object> add(String userId, Map<String, Object> body) {
        User user = requireUser(userId);
        if (body == null) {
            throw new BusinessException("请求参数不能为空");
        }

        String productId = text(body.get("productId"));
        if (productId.isEmpty()) {
            throw new BusinessException("请选择要加入的商品");
        }
        int count = parseCount(body.get("count"), 1);

        Product product = productMapper.selectById(productId);
        if (product == null) {
            throw new BusinessException("商品不存在或已删除");
        }
        if (user.getId().equals(product.getUserId())) {
            throw new BusinessException("不能购买自己发布的货源");
        }
        checkBuyable(product);

        Cart existing = cartMapper.selectByUserAndProduct(user.getId(), product.getId());
        int target = (existing == null ? 0 : existing.getCount()) + count;
        if (target > product.getStock()) {
            throw new BusinessException("库存仅剩 " + product.getStock() + " " + product.getUnit()
                    + (existing == null ? "" : "，购物车已有 " + existing.getCount() + " " + product.getUnit()));
        }

        String cartId;
        if (existing == null) {
            Cart cart = new Cart();
            cart.setId(IdUtil.next("C"));
            cart.setUserId(user.getId());
            cart.setProductId(product.getId());
            cart.setCount(count);
            cart.setUnit(product.getUnit());
            cart.setUnitPrice(product.getPrice());
            cart.setAddedAt(LocalDateTime.now());
            cartMapper.insert(cart);
            cartId = cart.getId();
        } else {
            cartMapper.updateCount(existing.getId(), user.getId(), target);
            cartId = existing.getId();
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("cartId", cartId);
        data.put("productId", product.getId());
        data.put("productName", product.getName());
        data.put("count", target);
        data.put("unit", product.getUnit());
        data.put("unitPrice", product.getPrice());
        return data;
    }

    /**
     * 购物车列表 + 合计金额
     *
     * 失效商品（下架、未过审、售罄）不计入合计，前端置灰只留删除按钮。
     */
    public Map<String, Object> list(String userId) {
        User user = requireUser(userId);
        List<Cart> rows = cartMapper.selectByUserId(user.getId());

        List<Map<String, Object>> items = new ArrayList<>(rows.size());
        BigDecimal totalAmount = BigDecimal.ZERO;
        int totalCount = 0;
        int invalidCount = 0;

        for (Cart c : rows) {
            boolean onSale = c.getAuditStatus() != null && c.getAuditStatus() == 1
                    && c.getStatus() != null && c.getStatus() == 1;
            boolean enough = c.getStock() != null && c.getStock() > 0;
            boolean overStock = enough && c.getCount() > c.getStock();
            boolean valid = onSale && enough && !overStock;

            String reason = "";
            if (!onSale) {
                reason = c.getAuditStatus() != null && c.getAuditStatus() == 0 ? "审核中" : "已下架";
            } else if (!enough) {
                reason = "已售罄";
            } else if (overStock) {
                reason = "库存不足";
            }

            BigDecimal price = c.getUnitPrice() == null ? BigDecimal.ZERO : c.getUnitPrice();
            BigDecimal subtotal = price.multiply(BigDecimal.valueOf(c.getCount())).setScale(2, RoundingMode.HALF_UP);
            boolean priceChanged = c.getPrice() != null && c.getPrice().compareTo(price) != 0;

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", c.getId());
            item.put("productId", c.getProductId());
            item.put("name", c.getProductName());
            item.put("category", c.getCategory());
            item.put("cover", c.getCover());
            item.put("farmerName", c.getFarmerName());
            item.put("unit", c.getUnit());
            item.put("unitPrice", price);
            item.put("price", c.getPrice());
            item.put("priceChanged", priceChanged);
            item.put("count", c.getCount());
            item.put("stock", c.getStock());
            item.put("subtotal", subtotal);
            item.put("valid", valid);
            item.put("invalidReason", reason);
            item.put("addedAt", c.getAddedAt() == null ? "" : c.getAddedAt().format(DT));
            items.add(item);

            if (valid) {
                totalAmount = totalAmount.add(subtotal);
                totalCount += c.getCount();
            } else {
                invalidCount++;
            }
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("items", items);
        data.put("totalCount", totalCount);
        data.put("totalAmount", totalAmount.setScale(2, RoundingMode.HALF_UP));
        data.put("kinds", items.size());
        data.put("invalidCount", invalidCount);
        return data;
    }

    /**
     * 修改数量
     */
    public Map<String, Object> updateCount(String userId, String cartId, Map<String, Object> body) {
        User user = requireUser(userId);
        Cart cart = requireOwnCart(user.getId(), cartId);
        if (body == null || body.get("count") == null) {
            throw new BusinessException("请填写采购数量");
        }
        int count = parseCount(body.get("count"), 0);

        Product product = productMapper.selectById(cart.getProductId());
        if (product == null) {
            throw new BusinessException("商品已被删除，请从购物车中移除");
        }
        checkBuyable(product);
        if (count > product.getStock()) {
            throw new BusinessException("库存仅剩 " + product.getStock() + " " + product.getUnit());
        }

        cartMapper.updateCount(cart.getId(), user.getId(), count);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", cart.getId());
        data.put("count", count);
        data.put("subtotal", cart.getUnitPrice()
                .multiply(BigDecimal.valueOf(count))
                .setScale(2, RoundingMode.HALF_UP));
        return data;
    }

    /**
     * 删除一行
     */
    public void remove(String userId, String cartId) {
        User user = requireUser(userId);
        requireOwnCart(user.getId(), cartId);
        cartMapper.deleteById(cartId, user.getId());
    }

    /**
     * 清空购物车
     *
     * @return 清掉的行数
     */
    public int clear(String userId) {
        User user = requireUser(userId);
        return cartMapper.deleteByUserId(user.getId());
    }

    /* ---------------- 校验与工具 ---------------- */

    private void checkBuyable(Product product) {
        if (product.getAuditStatus() == null || product.getAuditStatus() != 1) {
            throw new BusinessException("该商品还未通过平台审核，暂时不能采购");
        }
        if (product.getStatus() == null || product.getStatus() != 1) {
            throw new BusinessException("该商品已下架");
        }
        if (product.getStock() == null || product.getStock() < 1) {
            throw new BusinessException("该商品已售罄");
        }
    }

    private Cart requireOwnCart(String userId, String cartId) {
        if (cartId == null || cartId.isBlank()) {
            throw new BusinessException("请选择购物车商品");
        }
        Cart cart = cartMapper.selectById(cartId.trim());
        if (cart == null) {
            throw new BusinessException("购物车中已没有这件商品");
        }
        if (!userId.equals(cart.getUserId())) {
            throw new BusinessException("只能操作自己的购物车");
        }
        return cart;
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

    private int parseCount(Object raw, int defaultValue) {
        if (raw == null || String.valueOf(raw).isBlank()) {
            if (defaultValue > 0) {
                return defaultValue;
            }
            throw new BusinessException("请填写采购数量");
        }
        String s = String.valueOf(raw).trim();
        BigDecimal value;
        try {
            value = new BigDecimal(s);
        } catch (NumberFormatException e) {
            throw new BusinessException("采购数量需为整数");
        }
        if (value.stripTrailingZeros().scale() > 0) {
            throw new BusinessException("采购数量需为整数");
        }
        int count = value.intValue();
        if (count < 1) {
            throw new BusinessException("采购数量至少为 1");
        }
        if (count > MAX_COUNT) {
            throw new BusinessException("单品采购数量不能超过 " + MAX_COUNT);
        }
        return count;
    }

    private String text(Object raw) {
        return raw == null ? "" : String.valueOf(raw).trim();
    }
}
