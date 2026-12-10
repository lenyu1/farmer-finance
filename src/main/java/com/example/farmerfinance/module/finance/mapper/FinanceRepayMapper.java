package com.example.farmerfinance.module.finance.mapper;

import com.example.farmerfinance.module.finance.entity.FinanceRepay;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 融资还款明细表 finance_repay
 */
@Mapper
public interface FinanceRepayMapper {

    /** 写一条还款明细 */
    int insert(FinanceRepay repay);

    /** 某笔申请的还款明细，按时间倒序 */
    List<FinanceRepay> selectByApplyId(@Param("applyId") String applyId);
}
