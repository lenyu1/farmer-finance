package com.example.farmerfinance.module.finance.mapper;

import com.example.farmerfinance.module.finance.entity.FinanceApply;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 融资申请表 finance_apply
 */
@Mapper
public interface FinanceApplyMapper {

    /** 提交申请 */
    int insert(FinanceApply apply);

    /** 按主键查单条，带申请人昵称 */
    FinanceApply selectById(@Param("id") String id);

    /** 资金方审核列表：按审核状态 / 关键词筛选，仅限指定银行（资金方代理的银行），按申请时间倒序 */
    List<FinanceApply> selectForAudit(@Param("auditStatus") Integer auditStatus,
                                      @Param("keyword") String keyword,
                                      @Param("bankId") String bankId,
                                      @Param("limit") int limit);

    /** 某用户（农户）自己的申请，按申请时间倒序，关键词匹配单号；
     *  auditStatus：null=全部，0=审核中(0待审核+1已通过)，2=已驳回，3=已放款 */
    List<FinanceApply> selectByUserId(@Param("userId") String userId,
                                      @Param("auditStatus") Integer auditStatus,
                                      @Param("keyword") String keyword,
                                      @Param("limit") int limit);

    /** 某用户各审核状态下的申请数，行结构 { status, cnt }，农户顶部统计用 */
    List<java.util.Map<String, Object>> countByUser(@Param("userId") String userId);

    /** 审核：写审核状态、意见与时间 */
    int updateAudit(@Param("id") String id,
                    @Param("auditStatus") Integer auditStatus,
                    @Param("auditOpinion") String auditOpinion,
                    @Param("updatedAt") LocalDateTime updatedAt);

    /** 放款：写放款方、核定金额，状态推进到 3 已放款 */
    int updateLend(@Param("id") String id,
                   @Param("lenderId") String lenderId,
                   @Param("approvedAmount") BigDecimal approvedAmount,
                   @Param("dueDate") LocalDate dueDate,
                   @Param("updatedAt") LocalDateTime updatedAt);

    /** 某审核状态下的申请数量（可限定银行），工作台顶部统计用 */
    int countByAudit(@Param("auditStatus") Integer auditStatus, @Param("bankId") String bankId);

    /** 还款结清：只有「已放款(3)」的申请能推进到「已还清(4)」，返回 0 表示状态已变化 */
    int markRepaid(@Param("id") String id);
}
