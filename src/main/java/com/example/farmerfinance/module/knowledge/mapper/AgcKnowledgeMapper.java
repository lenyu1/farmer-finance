package com.example.farmerfinance.module.knowledge.mapper;

import com.example.farmerfinance.module.knowledge.entity.AgcKnowledge;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 农业知识数据访问
 *
 * 列表/详情都联 user 取作者名，统一返回驼峰别名，前端直接用。
 */
@Mapper
public interface AgcKnowledgeMapper {

    /**
     * 文章分页
     *
     * @param status   1 已发布；null 表示不限（我的文章要看草稿）
     * @param authorId 非空时只看这个作者
     */
    List<Map<String, Object>> selectPage(@Param("category") String category,
                                         @Param("keyword") String keyword,
                                         @Param("authorId") String authorId,
                                         @Param("status") Integer status,
                                         @Param("offset") int offset,
                                         @Param("size") int size);

    int countPage(@Param("category") String category,
                  @Param("keyword") String keyword,
                  @Param("authorId") String authorId,
                  @Param("status") Integer status);

    /**
     * 详情，带作者信息
     */
    Map<String, Object> selectDetail(@Param("id") String id);

    /**
     * 原始行，编辑时回填用
     */
    AgcKnowledge selectRaw(@Param("id") String id);

    int increaseView(@Param("id") String id);

    /**
     * 各分类已发布篇数
     */
    List<Map<String, Object>> selectCategoryCounts();

    /**
     * 浏览量最高的几篇
     */
    List<Map<String, Object>> selectHot(@Param("limit") int limit);

    /**
     * 专家榜：按文章总浏览量排，其次是篇数
     */
    List<Map<String, Object>> selectExpertRank(@Param("limit") int limit);

    /**
     * 同分类的其他文章，详情页底部推荐
     */
    List<Map<String, Object>> selectRelated(@Param("category") String category,
                                            @Param("excludeId") String excludeId,
                                            @Param("limit") int limit);

    int insert(AgcKnowledge knowledge);

    int update(AgcKnowledge knowledge);

    int delete(@Param("id") String id);
}
