package com.example.farmerfinance.module.product.service;

import com.example.farmerfinance.common.exception.BusinessException;
import com.example.farmerfinance.common.util.FileUtil;
import com.example.farmerfinance.common.util.IdUtil;
import com.example.farmerfinance.module.order.mapper.OrderMapper;
import com.example.farmerfinance.module.product.entity.Product;
import com.example.farmerfinance.module.product.entity.ProductImage;
import com.example.farmerfinance.module.product.mapper.ProductImageMapper;
import com.example.farmerfinance.module.product.mapper.ProductMapper;
import com.example.farmerfinance.module.user.entity.User;
import com.example.farmerfinance.module.user.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 商品业务：发布货源、我的货源列表、删除商品
 *
 * 图片只存相对路径，文件在磁盘。删除商品时数据库靠外键级联清理，
 * 磁盘文件必须在这里显式删掉，否则会越积越多。
 */
@Service
public class ProductService {

    /** 与前端品类胶囊一致 */
    private static final Set<String> CATEGORIES = Set.of("粮食", "蔬菜", "水果", "禽畜", "水产");

    /** 每个商品最多 2 张图，第 1 张为封面 */
    private static final int MAX_IMAGES = 2;

    /** 我的货源一次返回的上限，农户自己商品不多，暂不分页 */
    private static final int LIST_LIMIT = 200;

    /** 货源大厅一次返回的上限，暂不分页，前端滚动浏览 */
    private static final int HALL_LIMIT = 60;

    /** 大厅排序白名单 */
    private static final Set<String> SORTS = Set.of("latest", "priceAsc", "priceDesc");

    private static final DateTimeFormatter DT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ProductMapper productMapper;
    private final ProductImageMapper productImageMapper;
    private final UserMapper userMapper;
    private final OrderMapper orderMapper;

    @Value("${app.upload-path}")
    private String uploadRoot;

    public ProductService(ProductMapper productMapper,
                          ProductImageMapper productImageMapper,
                          UserMapper userMapper,
                          OrderMapper orderMapper) {
        this.productMapper = productMapper;
        this.productImageMapper = productImageMapper;
        this.userMapper = userMapper;
        this.orderMapper = orderMapper;
    }

    /**
     * 发布货源
     *
     * @param userId 从请求头 X-User-Id 取到的当前用户
     * @param body   前端表单：name / category / price / unit / stock / detail / images[]
     */
    @Transactional
    public Map<String, Object> publish(String userId, Map<String, Object> body) {
        User farmer = requireFarmer(userId);
        if (body == null) {
            throw new BusinessException("请求参数不能为空");
        }

        Product product = new Product();
        List<String> images = applyForm(body, product, farmer);

        product.setId(IdUtil.next("P"));
        product.setUserId(farmer.getId());
        // 新发布的商品先进审核队列，审核通过后才出现在货源大厅
        product.setAuditStatus(0);
        product.setStatus(1);
        product.setListedAt(LocalDateTime.now());

        productMapper.insert(product);

        List<ProductImage> rows = new ArrayList<>(images.size());
        for (int i = 0; i < images.size(); i++) {
            ProductImage img = new ProductImage();
            img.setId(IdUtil.next("I"));
            img.setProductId(product.getId());
            img.setImageUrl(images.get(i));
            img.setSortOrder(i);
            rows.add(img);
        }
        productImageMapper.batchInsert(rows);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", product.getId());
        data.put("name", product.getName());
        data.put("statusText", "待审核");
        data.put("listedAt", product.getListedAt().format(DT));
        return data;
    }

    /**
     * 编辑商品：只能改自己的商品
     *
     * 内容改动后重新进入审核队列，避免「先发一个过审的商品，再改成别的东西」绕过审核。
     * 图片整体替换：新列表里没有的旧图会连同磁盘文件一起清掉。
     */
    @Transactional
    public Map<String, Object> update(String userId, String productId, Map<String, Object> body) {
        User farmer = requireFarmer(userId);
        if (productId == null || productId.isBlank()) {
            throw new BusinessException("请选择要编辑的商品");
        }
        if (body == null) {
            throw new BusinessException("请求参数不能为空");
        }

        Product product = productMapper.selectById(productId.trim());
        if (product == null) {
            throw new BusinessException("商品不存在或已删除");
        }
        if (!farmer.getId().equals(product.getUserId())) {
            throw new BusinessException("只能编辑自己发布的商品");
        }

        List<String> images = applyForm(body, product, farmer);
        List<String> oldUrls = productImageMapper.selectUrlsByProductId(product.getId());

        productMapper.update(product);

        productImageMapper.deleteByProductId(product.getId());
        List<ProductImage> rows = new ArrayList<>(images.size());
        for (int i = 0; i < images.size(); i++) {
            ProductImage img = new ProductImage();
            img.setId(IdUtil.next("I"));
            img.setProductId(product.getId());
            img.setImageUrl(images.get(i));
            img.setSortOrder(i);
            rows.add(img);
        }
        productImageMapper.batchInsert(rows);

        // 被移除的旧图数据库里已经没有引用了，磁盘文件也一起删掉
        for (String url : oldUrls) {
            if (!images.contains(url)) {
                FileUtil.deleteByUrl(url, farmer.getId(), uploadRoot);
            }
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", product.getId());
        data.put("name", product.getName());
        data.put("statusText", "待审核");
        data.put("listedAt", product.getListedAt() == null ? "" : product.getListedAt().format(DT));
        return data;
    }

    /**
     * 上架 / 下架：只能操作自己的商品，且只有审核通过的商品能上架
     *
     * @param body { status: 0 下架 / 1 上架 }
     */
    @Transactional
    public Map<String, Object> setStatus(String userId, String productId, Map<String, Object> body) {
        User farmer = requireFarmer(userId);
        if (productId == null || productId.isBlank()) {
            throw new BusinessException("请选择要操作的商品");
        }

        Product product = productMapper.selectById(productId.trim());
        if (product == null) {
            throw new BusinessException("商品不存在或已删除");
        }
        if (!farmer.getId().equals(product.getUserId())) {
            throw new BusinessException("只能操作自己发布的商品");
        }

        Integer status = asInt(body == null ? null : body.get("status"));
        if (status == null || (status != 0 && status != 1)) {
            throw new BusinessException("上下架状态不合法");
        }
        if (status == 1) {
            if (product.getAuditStatus() == null || product.getAuditStatus() != 1) {
                throw new BusinessException("商品审核通过后才能上架");
            }
            if (product.getStock() == null || product.getStock() <= 0) {
                throw new BusinessException("库存为 0，请先补充库存再上架");
            }
        }

        if (product.getStatus() != null && product.getStatus().equals(status)) {
            // 状态没变就不写库，避免 updated_at 被无意义刷新
            return statusResult(product.getId(), status);
        }

        productMapper.updateStatus(product.getId(), status);
        return statusResult(product.getId(), status);
    }

    private Map<String, Object> statusResult(String id, int status) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", id);
        data.put("status", status);
        data.put("statusText", status == 1 ? "在售" : "已下架");
        return data;
    }

    /** 把表单校验结果写进 product（新增与编辑共用），返回图片列表 */
    private List<String> applyForm(Map<String, Object> body, Product target, User farmer) {
        String name = text(body.get("name"));
        if (name.length() < 2) {
            throw new BusinessException("商品名称至少 2 个字");
        }
        if (name.length() > 30) {
            throw new BusinessException("商品名称不超过 30 个字");
        }

        String category = text(body.get("category"));
        if (!CATEGORIES.contains(category)) {
            throw new BusinessException("请选择商品品类");
        }

        BigDecimal price = parsePrice(body.get("price"));
        String unit = text(body.get("unit"));
        if (unit.isEmpty()) {
            throw new BusinessException("请选择计价单位");
        }
        if (unit.length() > 10) {
            throw new BusinessException("单位最多 10 个字");
        }

        int stock = parseStock(body.get("stock"));

        String detail = text(body.get("detail"));
        if (detail.length() > 500) {
            throw new BusinessException("商品描述不超过 500 字");
        }

        List<String> images = parseImages(body.get("images"), farmer.getId());
        if (images.isEmpty()) {
            throw new BusinessException("请至少上传 1 张商品图片");
        }
        if (images.size() > MAX_IMAGES) {
            throw new BusinessException("最多上传 " + MAX_IMAGES + " 张图片");
        }

        target.setName(name);
        target.setCategory(category);
        target.setPrice(price);
        target.setUnit(unit);
        target.setStock(stock);
        target.setProductDetail(detail.isEmpty() ? null : detail);
        return images;
    }

    /**
     * 我的货源：当前农户发布的全部商品，按上架时间倒序
     */
    public List<Map<String, Object>> listMine(String userId) {
        User farmer = requireFarmer(userId);
        List<Product> list = productMapper.selectByUserId(farmer.getId(), LIST_LIMIT);

        List<Map<String, Object>> result = new ArrayList<>(list.size());
        for (Product p : list) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", p.getId());
            item.put("name", p.getName());
            item.put("category", p.getCategory());
            item.put("price", p.getPrice());
            item.put("unit", p.getUnit());
            item.put("stock", p.getStock());
            item.put("cover", p.getCover());
            item.put("auditStatus", p.getAuditStatus());
            item.put("auditRemark", p.getAuditRemark() == null ? "" : p.getAuditRemark());
            item.put("statusText", statusText(p));
            item.put("listedAt", p.getListedAt() == null ? "" : p.getListedAt().format(DT));
            result.add(item);
        }
        return result;
    }

    /**
     * 货源大厅：所有买家都能看到的在售商品
     *
     * 与“我的货源”的区别是只出审核通过（audit_status=1）、在售（status=1）且还有库存的商品。
     *
     * @param category 品类，空或“全部”表示不筛选
     * @param keyword  商品名或农户昵称的关键词，可空
     * @param sort     latest / priceAsc / priceDesc，其它值按 latest 处理
     */
    public List<Map<String, Object>> listHall(String category, String keyword, String sort) {
        String cat = text(category);
        if (!cat.isEmpty() && !"全部".equals(cat) && !CATEGORIES.contains(cat)) {
            throw new BusinessException("品类不存在");
        }
        String kw = text(keyword);
        if (kw.length() > 30) {
            throw new BusinessException("搜索关键词最多 30 个字");
        }
        String order = text(sort);
        if (!SORTS.contains(order)) {
            order = "latest";
        }

        List<Product> list = productMapper.selectForHall(
                "全部".equals(cat) ? null : cat,
                kw.isEmpty() ? null : kw,
                order,
                HALL_LIMIT);

        List<Map<String, Object>> result = new ArrayList<>(list.size());
        for (Product p : list) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", p.getId());
            item.put("name", p.getName());
            item.put("category", p.getCategory());
            item.put("price", p.getPrice());
            item.put("unit", p.getUnit());
            item.put("stock", p.getStock());
            item.put("viewCount", p.getViewCount() == null ? 0 : p.getViewCount());
            item.put("cover", p.getCover());
            item.put("farmerName", p.getFarmerName());
            item.put("listedAt", p.getListedAt() == null ? "" : p.getListedAt().format(DT));
            item.put("hoursAgo", hoursAgo(p.getListedAt()));
            result.add(item);
        }
        return result;
    }

    /**
     * 商品详情
     *
     * 未通过审核或已下架的商品，只有发布者本人和管理员能看，其他人一律按“不存在”处理，
     * 避免买家通过猜 id 看到还在审核中的货源。
     */
    public Map<String, Object> detail(String userId, String productId) {
        if (productId == null || productId.isBlank()) {
            throw new BusinessException("商品不存在");
        }

        Product p = productMapper.selectDetailById(productId.trim());
        if (p == null) {
            throw new BusinessException("商品不存在或已删除");
        }

        boolean onSale = p.getAuditStatus() != null && p.getAuditStatus() == 1
                && p.getStatus() != null && p.getStatus() == 1;
        if (!onSale) {
            User viewer = loginUser(userId);
            boolean allowed = viewer != null
                    && (viewer.getId().equals(p.getUserId()) || "ADMIN".equals(viewer.getRole()));
            if (!allowed) {
                throw new BusinessException("该商品已下架或未通过审核");
            }
        }

        // 能走到这里说明这次浏览是有效的，浏览量加一
        // 用数据库自增而不是读出来加一再写回，避免并发下丢失计数
        productMapper.increaseViewCount(p.getId());
        int viewCount = (p.getViewCount() == null ? 0 : p.getViewCount()) + 1;

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("id", p.getId());
        data.put("name", p.getName());
        data.put("category", p.getCategory());
        data.put("price", p.getPrice());
        data.put("unit", p.getUnit());
        data.put("stock", p.getStock());
        data.put("viewCount", viewCount);
        data.put("detail", p.getProductDetail() == null ? "" : p.getProductDetail());
        data.put("images", productImageMapper.selectUrlsByProductId(p.getId()));
        data.put("farmerId", p.getUserId());
        data.put("farmerName", p.getFarmerName() == null ? "农户" : p.getFarmerName());
        data.put("farmerPhone", maskPhone(p.getFarmerPhone()));
        data.put("statusText", statusText(p));
        data.put("onSale", onSale);
        data.put("listedAt", p.getListedAt() == null ? "" : p.getListedAt().format(DT));
        return data;
    }

    /**
     * 删除商品：先删数据库（图片记录由外键级联删除），再删磁盘上的图片文件
     *
     * @return 实际删除的图片文件数量
     */
    public int delete(String userId, String productId) {
        User farmer = requireFarmer(userId);
        if (productId == null || productId.isBlank()) {
            throw new BusinessException("请选择要删除的商品");
        }

        Product product = productMapper.selectById(productId.trim());
        if (product == null) {
            throw new BusinessException("商品不存在或已删除");
        }
        if (!farmer.getId().equals(product.getUserId())) {
            throw new BusinessException("只能删除自己发布的商品");
        }

        // order.fk_order_product 是 ON DELETE RESTRICT：只要被下过单，
        // 数据库就会拒绝物理删除。这里提前拦住，给业务提示而不是抛外键异常。
        int orderCount = orderMapper.countByProductId(product.getId());
        if (orderCount > 0) {
            throw new BusinessException("该商品已有 " + orderCount + " 笔订单，不能删除；"
                    + "订单记录需要保留商品信息，如需停售请联系管理员下架");
        }

        // 先取出图片路径，删商品后 product_image 记录就查不到了
        List<String> urls = productImageMapper.selectUrlsByProductId(product.getId());
        productMapper.deleteById(product.getId());

        int removed = 0;
        for (String url : urls) {
            if (FileUtil.deleteByUrl(url, product.getUserId(), uploadRoot)) {
                removed++;
            }
        }
        return removed;
    }

    /* ---------------- 校验与工具 ---------------- */

    /** 距离上架过去了多少小时，大厅用来算“新上架”角标 */
    private int hoursAgo(LocalDateTime listedAt) {
        if (listedAt == null) {
            return 9999;
        }
        long minutes = Duration.between(listedAt, LocalDateTime.now()).toMinutes();
        if (minutes < 0) {
            return 0;
        }
        return (int) (minutes / 60);
    }

    /** 手机号脱敏：138****0001，详情页展示用 */
    private String maskPhone(String phone) {
        if (phone == null || phone.length() < 7) {
            return "";
        }
        return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
    }

    /** 可选的登录用户：没登录返回 null，不抛异常 */
    private User loginUser(String userId) {
        if (userId == null || userId.isBlank()) {
            return null;
        }
        return userMapper.selectById(userId.trim());
    }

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
            throw new BusinessException("只有农户可以管理货源");
        }
        return user;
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

    private String text(Object raw) {
        return raw == null ? "" : String.valueOf(raw).trim();
    }

    private BigDecimal parsePrice(Object raw) {
        String s = text(raw);
        if (s.isEmpty()) {
            throw new BusinessException("请填写单价");
        }
        BigDecimal price;
        try {
            price = new BigDecimal(s);
        } catch (NumberFormatException e) {
            throw new BusinessException("单价格式不正确");
        }
        if (price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("单价需大于 0");
        }
        if (price.compareTo(new BigDecimal("999999")) > 0) {
            throw new BusinessException("单价超出范围");
        }
        return price.setScale(2, RoundingMode.HALF_UP);
    }

    /** 宽松解析整数：数字或纯数字字符串都接受，解析不了返回 null 由调用方判断 */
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

    private int parseStock(Object raw) {
        String s = text(raw);
        if (s.isEmpty()) {
            throw new BusinessException("请填写库存");
        }
        BigDecimal stock;
        try {
            stock = new BigDecimal(s);
        } catch (NumberFormatException e) {
            throw new BusinessException("库存需为大于 0 的整数");
        }
        if (stock.stripTrailingZeros().scale() > 0) {
            throw new BusinessException("库存需为大于 0 的整数");
        }
        int value = stock.intValue();
        if (value < 1) {
            throw new BusinessException("库存需为大于 0 的整数");
        }
        if (value > 9999999) {
            throw new BusinessException("库存超出范围");
        }
        return value;
    }

    /**
     * 校验图片数组：1-2 张、不重复、必须是本人上传的、文件确实存在
     */
    private List<String> parseImages(Object raw, String userId) {
        if (!(raw instanceof List<?> rawList)) {
            throw new BusinessException("请至少上传 1 张商品图片");
        }
        if (rawList.isEmpty()) {
            throw new BusinessException("请至少上传 1 张商品图片");
        }
        if (rawList.size() > MAX_IMAGES) {
            throw new BusinessException("最多上传 " + MAX_IMAGES + " 张图片");
        }

        Set<String> distinct = new LinkedHashSet<>();
        for (Object o : rawList) {
            String url = text(o);
            if (url.isEmpty()) {
                continue;
            }
            Path file = FileUtil.resolveOwnedPath(url, userId, uploadRoot);
            if (file == null) {
                // 路径不属于当前用户，或含 ../ 等可疑字符，一律拒绝
                throw new BusinessException("图片路径不合法，请重新上传");
            }
            if (!Files.exists(file)) {
                throw new BusinessException("图片已失效，请重新上传");
            }
            distinct.add(url);
        }

        if (distinct.isEmpty()) {
            throw new BusinessException("请至少上传 1 张商品图片");
        }
        return new ArrayList<>(distinct);
    }
}
