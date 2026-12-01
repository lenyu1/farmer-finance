package com.example.farmerfinance.module.finance.mapper;

import com.example.farmerfinance.module.finance.entity.FinanceMaterial;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 融资材料表 finance_material
 */
@Mapper
public interface FinanceMaterialMapper {

    /** 新增一条材料记录 */
    int insert(FinanceMaterial material);

    /** 某条融资申请下的全部材料，按上传时间正序 */
    List<FinanceMaterial> selectByApplyId(@Param("applyId") String applyId);

    /** 删除某条融资申请下的全部材料（重新提交时清理旧材料用） */
    int deleteByApplyId(@Param("applyId") String applyId);
}
