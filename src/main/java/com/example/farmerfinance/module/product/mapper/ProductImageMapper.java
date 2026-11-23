package com.example.farmerfinance.module.product.mapper;

import com.example.farmerfinance.module.product.entity.ProductImage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 商品图片表 product_image
 */
@Mapper
public interface ProductImageMapper {

    /**
     * 批量插入商品的图片，sort_order 为 0 的是封面
     */
    int batchInsert(@Param("list") List<ProductImage> list);

    /**
     * 查某个商品的全部图片路径，删除商品前用来清理磁盘文件
     */
    List<String> selectUrlsByProductId(@Param("productId") String productId);

    /**
     * 统计某张图片被多少个商品引用，删除单张图片前用来判断是否还能删
     */
    int countByUrl(@Param("url") String url);

    /**
     * 清空某个商品的图片记录，编辑商品时先删后插
     */
    int deleteByProductId(@Param("productId") String productId);
}
