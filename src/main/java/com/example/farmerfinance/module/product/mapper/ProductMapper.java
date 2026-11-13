package com.example.farmerfinance.module.product.mapper;

import com.example.farmerfinance.module.product.entity.Product;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 商品表 product
 */
@Mapper
public interface ProductMapper {

    /**
     * 新增商品（发布货源）
     */
    int insert(Product product);

    /**
     * 查某个农户发布的全部商品，附带封面图路径，按上架时间倒序
     */
    List<Product> selectByUserId(@Param("userId") String userId, @Param("limit") int limit);

    /**
     * 按主键查询，删除前用来校验归属
     */
    Product selectById(@Param("id") String id);

    /**
     * 删除商品，product_image 由外键 ON DELETE CASCADE 一起清理
     */
    int deleteById(@Param("id") String id);

    /**
     * 后台商品列表：可按审核状态与关键词（商品名/农户名/手机号）筛选，带封面与农户信息
     */
    List<Product> selectForAdmin(@Param("auditStatus") Integer auditStatus,
                                 @Param("keyword") String keyword,
                                 @Param("limit") int limit);

    /**
     * 审核商品：写入审核结果、审核意见与审核时间
     */
    int updateAudit(@Param("id") String id,
                    @Param("auditStatus") Integer auditStatus,
                    @Param("auditRemark") String auditRemark,
                    @Param("auditedAt") java.time.LocalDateTime auditedAt);

    /**
     * 修改上下架状态
     */
    int updateStatus(@Param("id") String id, @Param("status") Integer status);

    /**
     * 按审核状态统计数量，后台顶部数字用
     */
    int countByAudit(@Param("auditStatus") Integer auditStatus);
}
