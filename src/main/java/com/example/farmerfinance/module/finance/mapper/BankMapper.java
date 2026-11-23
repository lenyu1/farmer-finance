package com.example.farmerfinance.module.finance.mapper;

import com.example.farmerfinance.module.finance.entity.Bank;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 银行表 bank
 */
@Mapper
public interface BankMapper {

    /** 全部银行，按名称排序 */
    List<Bank> selectAll();

    /** 按主键查银行 */
    Bank selectById(@Param("id") String id);
}
