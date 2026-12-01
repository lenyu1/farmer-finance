package com.example.farmerfinance.module.message.mapper;

import com.example.farmerfinance.module.message.entity.Message;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 消息表 message
 *
 * 会话按「双方用户」聚合，不按商品拆：
 * 同一个买家问同一个农户的十件货，仍然是一条会话，商品只作为咨询上下文出现。
 */
@Mapper
public interface MessageMapper {

    /**
     * 发一条消息
     */
    int insert(Message message);

    /**
     * 会话列表：每个对话对象只取最新那一条消息，并附带该会话的未读数
     * 用窗口函数 ROW_NUMBER 分组，MySQL 8 支持
     */
    List<Message> selectConversations(@Param("userId") String userId);

    /**
     * 某个会话的消息分页，按时间倒序，Service 里翻成聊天顺序
     */
    List<Message> selectThread(@Param("userId") String userId,
                               @Param("peerId") String peerId,
                               @Param("offset") int offset,
                               @Param("size") int size);

    /**
     * 某个会话的消息总数，用于分页
     */
    int countThread(@Param("userId") String userId, @Param("peerId") String peerId);

    /**
     * 游标之后别人发给我的新消息，按时间正序，用于新消息弹窗
     *
     * 游标是（时间, ID）二元组：同一毫秒里连发多条时靠 ID 继续往后翻，不会漏也不会重复。
     *
     * @param sinceTime 游标时间
     * @param sinceId   游标消息ID，可为空串（基线只有时间没有消息）
     * @param limit     最多返回几条
     */
    List<Message> selectReceivedSince(@Param("userId") String userId,
                                      @Param("sinceTime") LocalDateTime sinceTime,
                                      @Param("sinceId") String sinceId,
                                      @Param("limit") int limit);

    /**
     * 我的未读总数，导航栏角标用
     */
    int countUnread(@Param("userId") String userId);

    /**
     * 未读的预约通知（type=4 预约发起 / type=5 预约时间到），
     * 用于登录后补弹离线期间错过的预约提醒。
     */
    List<Message> selectUnreadAppointNotices(@Param("userId") String userId);

    /**
     * 把预约通知标记已读（弹窗消费后，避免重复弹）
     */
    int markAppointNoticesRead(@Param("userId") String userId);

    /**
     * 把某个会话里对方发给我的消息全部标记已读
     */
    int markRead(@Param("userId") String userId, @Param("peerId") String peerId);
}
