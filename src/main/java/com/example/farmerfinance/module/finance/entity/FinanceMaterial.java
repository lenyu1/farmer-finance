package com.example.farmerfinance.module.finance.entity;

import java.time.LocalDateTime;

/**
 * 融资材料表 finance_material
 *
 * 农户发起融资申请时上传的证明材料（土地承包合同、银行流水等），
 * 一条申请可挂多个材料，文件本体存磁盘，这里只存相对路径。
 */
public class FinanceMaterial {

    /** 材料ID */
    private String id;

    /** 关联的融资申请ID */
    private String applyId;

    /** 材料名称，如「土地承包合同」「银行流水」 */
    private String materialName;

    /** 材料文件存储路径（相对路径，如 /upload/finance_resources/...） */
    private String filePath;

    /** 上传时间 */
    private LocalDateTime createdAt;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getApplyId() {
        return applyId;
    }

    public void setApplyId(String applyId) {
        this.applyId = applyId;
    }

    public String getMaterialName() {
        return materialName;
    }

    public void setMaterialName(String materialName) {
        this.materialName = materialName;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
