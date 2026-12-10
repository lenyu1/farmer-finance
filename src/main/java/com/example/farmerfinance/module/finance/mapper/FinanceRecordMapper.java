package com.example.farmerfinance.module.finance.mapper;

import com.example.farmerfinance.module.finance.entity.FinanceRecord;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

/**
 * 融资记录表 finance_record
 */
@Mapper
public interface FinanceRecordMapper {

    /** 写一条放款记录 */
    int insert(FinanceRecord record);

    /** 某笔申请下的放款记录 */
    List<FinanceRecord> selectByApplyId(@Param("applyId") String applyId);

    /** 某资金方累计放款金额 */
    BigDecimal sumLentAmount(@Param("investorId") String investorId);

    /** 还款后回写已还金额与还款状态：0未还款/1部分还款/2已还清 */
    int updateRepay(@Param("applyId") String applyId,
                    @Param("repayAmount") BigDecimal repayAmount,
                    @Param("repayStatus") Integer repayStatus);

    /**
     * 部分还款：在原已还金额上累加，条件为「累加后不超过放款金额」
     *
     * @param settledAt 结清时间，未结清时传 null
     * @return 影响行数，0 表示金额超限或并发冲突
     */
    int addRepay(@Param("applyId") String applyId,
                 @Param("amount") BigDecimal amount,
                 @Param("repayStatus") Integer repayStatus,
                 @Param("settledAt") java.time.LocalDateTime settledAt);
}
