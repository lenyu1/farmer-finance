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
}
