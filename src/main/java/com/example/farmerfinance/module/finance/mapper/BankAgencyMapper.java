package com.example.farmerfinance.module.finance.mapper;

import com.example.farmerfinance.module.finance.entity.BankAgency;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 银行代理表 bank_agency
 */
@Mapper
public interface BankAgencyMapper {

    /** 建立代理关系 */
    int insert(BankAgency agency);

    /** 某资金方代理的银行列表（带银行名），通常只有一行 */
    List<BankAgency> selectByAgentId(@Param("agentId") String agentId);
}
