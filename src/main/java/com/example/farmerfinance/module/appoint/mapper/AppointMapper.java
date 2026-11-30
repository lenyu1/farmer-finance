package com.example.farmerfinance.module.appoint.mapper;

import com.example.farmerfinance.module.appoint.entity.Appoint;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 预约数据访问
 *
 * 列表/详情都联 user 取专家与预约人的姓名，统一返回驼峰别名，前端直接用。
 */
@Mapper
public interface AppointMapper {

    /**
     * 专家列表：按角色 EXPERT 过滤，带预约次数与知识总阅读量，
     * 支持领域（按该专家发布最多的知识分类反推）、关键词、排序与分页。
     */
    List<Map<String, Object>> selectExperts(@Param("category") String category,
                                            @Param("keyword") String keyword,
                                            @Param("sort") String sort,
                                            @Param("offset") int offset,
                                            @Param("size") int size);

    int countExperts(@Param("category") String category,
                     @Param("keyword") String keyword);

    /**
     * 排行榜：综合热度 = 预约次数 * 1000 + 知识总阅读量
     */
    List<Map<String, Object>> selectRank(@Param("limit") int limit);

    /**
     * 我发起的预约（预约人视角），按时间倒序
     */
    List<Appoint> selectByUser(@Param("userId") String userId);

    /**
     * 我收到的预约（专家视角），按时间倒序
     */
    List<Appoint> selectByExpert(@Param("expertId") String expertId);

    /**
     * 按主键查预约（处理预约前校验归属）
     */
    Appoint selectById(@Param("id") String id);

    int insert(Appoint appoint);

    int updateStatus(@Param("id") String id, @Param("status") Integer status);
}
