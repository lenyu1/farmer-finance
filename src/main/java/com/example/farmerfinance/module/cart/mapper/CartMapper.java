package com.example.farmerfinance.module.cart.mapper;

import com.example.farmerfinance.module.cart.entity.Cart;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 购物车表 cart
 */
@Mapper
public interface CartMapper {

    /**
     * 加入购物车（同一商品重复加入时在 Service 里改成累加）
     */
    int insert(Cart cart);

    /**
     * 查某用户购物车里是否已有这件商品，用来判断累加还是新增
     */
    Cart selectByUserAndProduct(@Param("userId") String userId,
                                @Param("productId") String productId);

    /**
     * 购物车列表：带商品名称、封面、库存、上下架状态和卖家昵称
     */
    List<Cart> selectByUserId(@Param("userId") String userId);

    /**
     * 按主键查，修改数量前校验归属
     */
    Cart selectById(@Param("id") String id);

    /**
     * 改数量，同时带上 user_id 条件，避免改到别人的行
     */
    int updateCount(@Param("id") String id,
                    @Param("userId") String userId,
                    @Param("count") Integer count);

    /**
     * 删除一行
     */
    int deleteById(@Param("id") String id, @Param("userId") String userId);

    /**
     * 清空该用户的购物车
     */
    int deleteByUserId(@Param("userId") String userId);
}
