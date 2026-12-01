package com.example.farmerfinance.module.announcement.mapper;

import com.example.farmerfinance.module.announcement.entity.Announcement;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 平台公告表 announcement
 */
@Mapper
public interface AnnouncementMapper {

    /**
     * 公开列表：只出状态为「显示」的公告，置顶优先、按发布时间倒序
     */
    List<Announcement> selectVisible(@Param("limit") int limit);

    /**
     * 管理端列表：全部公告（含隐藏），置顶优先、按发布时间倒序
     */
    List<Announcement> selectAll(@Param("limit") int limit);

    /**
     * 按主键查询
     */
    Announcement selectById(@Param("id") String id);

    /**
     * 新增公告
     */
    int insert(Announcement announcement);

    /**
     * 编辑公告：更新标题、内容、置顶、显示状态与更新时间
     */
    int update(Announcement announcement);

    /**
     * 删除公告
     */
    int deleteById(@Param("id") String id);
}
