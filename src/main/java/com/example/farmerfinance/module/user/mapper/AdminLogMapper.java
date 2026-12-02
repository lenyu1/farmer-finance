package com.example.farmerfinance.module.user.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

/**
 * 管理员操作日志：审核商品/需求、删除评价、启用禁用账号都会写一条。
 * 个人主页的「最近管理动作」读的就是这张表。
 */
@Mapper
public interface AdminLogMapper {

    int insert(@Param("id") String id,
               @Param("adminId") String adminId,
               @Param("action") String action,
               @Param("targetType") String targetType,
               @Param("targetId") String targetId,
               @Param("targetName") String targetName,
               @Param("reason") String reason);

    List<Map<String, Object>> selectRecent(@Param("limit") int limit);
}
