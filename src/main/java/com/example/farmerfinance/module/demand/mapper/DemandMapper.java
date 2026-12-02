package com.example.farmerfinance.module.demand.mapper;

import com.example.farmerfinance.module.demand.entity.Demand;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 需求表 demand
 */
@Mapper
public interface DemandMapper {

    /**
     * 发布需求
     */
    int insert(Demand demand);

    /**
     * 按主键查单条，带发布人昵称与手机号
     */
    Demand selectById(@Param("id") String id);

    /**
     * 需求大厅：按品类 / 状态 / 关键词筛选，按发布时间倒序
     *
     * 已关闭(status=2)的需求只有发布人本人和管理员能看到，
     * viewerId 为当前登录用户，isAdmin 标记是否管理员。
     */
    List<Demand> selectHall(@Param("category") String category,
                            @Param("status") Integer status,
                            @Param("keyword") String keyword,
                            @Param("viewerId") String viewerId,
                            @Param("isAdmin") boolean isAdmin,
                            @Param("limit") int limit);

    /**
     * 某用户发布的全部需求，按发布时间倒序
     */
    List<Demand> selectByUserId(@Param("userId") String userId, @Param("limit") int limit);

    /**
     * 改状态（关闭 / 标记匹配）
     */
    int updateStatus(@Param("id") String id, @Param("status") Integer status);

    /**
     * 编辑需求：改动内容后重新进入审核队列（audit_status 归 0）
     */
    int update(Demand demand);

    /**
     * 后台审核列表，auditStatus 为空查全部，带发布人昵称
     */
    List<Demand> selectForAdmin(@Param("auditStatus") Integer auditStatus,
                                @Param("keyword") String keyword,
                                @Param("limit") int limit);

    /**
     * 审核需求：写审核状态、意见与时间
     */
    int updateAudit(@Param("id") String id,
                    @Param("auditStatus") Integer auditStatus,
                    @Param("auditRemark") String auditRemark,
                    @Param("auditedAt") LocalDateTime auditedAt);

    /**
     * 某审核状态下的需求数量，后台顶部统计用
     */
    int countByAudit(@Param("auditStatus") Integer auditStatus);

    /**
     * 删除需求
     */
    int deleteById(@Param("id") String id);
}
