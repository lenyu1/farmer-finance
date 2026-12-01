package com.example.farmerfinance.module.home.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.Map;

/**
 * 首页待办计数
 *
 * 待办全部由业务表实时聚合，不落库：
 * 业务处理完成后对应数量自然变为 0，前端就不再显示该条，
 * 因此不需要"已处理"标记表。
 */
@Mapper
public interface HomeMapper {

    /**
     * 农户：待发货订单、融资审核中、融资被驳回、未读消息
     */
    Map<String, Object> farmerTodo(@Param("userId") String userId);

    /**
     * 投资方：待付款订单、待收货订单、需求待审核、未读消息
     */
    Map<String, Object> investorTodo(@Param("userId") String userId);

    /**
     * 资金方：本行待审核融资、本行待放款、未读消息
     */
    Map<String, Object> funderTodo(@Param("userId") String userId);

    /**
     * 专家：待确认预约、待回复提问、草稿文章、未读消息
     */
    Map<String, Object> expertTodo(@Param("userId") String userId);

    /**
     * 管理员：待审商品、待审需求、待审融资、未读消息
     */
    Map<String, Object> adminTodo(@Param("userId") String userId);
}
