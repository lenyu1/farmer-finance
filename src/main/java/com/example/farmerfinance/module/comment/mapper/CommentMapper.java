package com.example.farmerfinance.module.comment.mapper;

import com.example.farmerfinance.module.comment.entity.Comment;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface CommentMapper {

    /**
     * 某个对象下的评论，倒序，带评论人昵称与身份
     */
    List<Comment> selectByTarget(@Param("targetType") String targetType,
                                 @Param("targetId") String targetId,
                                 @Param("offset") int offset,
                                 @Param("limit") int limit);

    /**
     * 某个对象下的评论总数
     */
    int countByTarget(@Param("targetType") String targetType,
                      @Param("targetId") String targetId);

    /**
     * 取出全部评分，Service 里算平均分与星级分布
     */
    List<Integer> selectScores(@Param("targetType") String targetType,
                               @Param("targetId") String targetId);

    /**
     * 查某个用户对某个对象是否已经评论过
     */
    Comment selectByUserAndTarget(@Param("userId") String userId,
                                  @Param("targetType") String targetType,
                                  @Param("targetId") String targetId);

    /**
     * 按 ID 查评论，删除前校验归属
     */
    Comment selectById(@Param("id") String id);

    int insert(Comment comment);

    /**
     * 删除，带上 userId 保证只能删自己的
     */
    int deleteById(@Param("id") String id, @Param("userId") String userId);

    /**
     * 知识文章作者清理自己文章下的讨论，权限已在 Service 校验
     */
    int deleteAsAuthor(@Param("id") String id);

    /**
     * 对象被删除时一并清掉它的评论，避免留下孤立数据
     */
    int deleteByTarget(@Param("targetType") String targetType,
                       @Param("targetId") String targetId);

    /**
     * 统计该用户对这件商品「已完成」的订单数
     * 只有 order_status = 3（已完成）的订单才允许评价，评价资格以此为准
     */
    int countFinishedOrders(@Param("userId") String userId,
                            @Param("productId") String productId);
}
