package com.example.farmerfinance.module.appoint.mapper;

import com.example.farmerfinance.module.appoint.entity.Appoint;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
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

    /**
     * 预约人软删除：deleted_by_user = 1（预约人视角隐藏，专家仍可见）
     */
    int markDeletedByUser(@Param("id") String id);

    /**
     * 专家软删除：deleted_by_expert = 1（专家视角隐藏，预约人仍可见）
     */
    int markDeletedByExpert(@Param("id") String id);

    /**
     * 物理删除一条预约记录（双方都软删除后彻底清除）
     */
    int deleteById(@Param("id") String id);

    /**
     * 惰性过期：把「待确认」且预约时间已过的预约批量改成「已取消」(3)
     */
    int expirePending();

    /**
     * 惰性过期：把「已确认」且结束时间已过的预约批量改成「已完成」(2)
     */
    int expireConfirmed();

    /**
     * 查两个人之间「进行中」的预约数（status=1 且结束时间未过），
     * 用于发消息时判断是否还允许继续聊（预约结束即停止聊天）。
     */
    int countActiveBetween(@Param("userA") String userA, @Param("userB") String userB);

    /**
     * 查两个人之间「已结束」的预约数（已完成 status=2，或已确认但结束时间已过）。
     * 用于发消息时判断：有过已结束预约、又没有进行中预约时，禁止继续聊天。
     */
    int countEndedBetween(@Param("userA") String userA, @Param("userB") String userB);

    /**
     * 同一预约人在给定时间段内、状态为待确认/已确认的重合预约数。
     * 用于提交预约时校验：预约人自己的时间不能撞车。
     */
    int countOverlapByUser(@Param("userId") String userId,
                           @Param("start") LocalDateTime start,
                           @Param("end") LocalDateTime end);

    /**
     * 同一专家在给定时间段内、状态为待确认/已确认的重合预约数。
     * 用于提交预约时校验：专家时间不能被重复占用。
     */
    int countOverlapByExpert(@Param("expertId") String expertId,
                             @Param("start") LocalDateTime start,
                             @Param("end") LocalDateTime end);

    /**
     * 查「预约时间已到、但还没提醒专家」的预约（status=1 已确认、reminded=0、时间已到），
     * 用于惰性生成「预约时间到」提醒。联 user 带出预约人姓名与身份。
     */
    List<Appoint> selectDueUnreminded();

    /**
     * 标记某条预约「已提醒」，防止重复提醒。
     */
    int markReminded(@Param("id") String id);
}
