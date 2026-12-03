package com.chengchuan.erp.vo;

import com.chengchuan.erp.entity.*;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class PurchaseVO extends PurchaseOrder {
    private String supplierName;
    private String warehouseName;
    private List<PurchaseLine> lines;
    private List<GoodsReceipt> receipts;
    private List<PurchaseReturn> purchaseReturns;
    private List<Settlement> settlements;
    private List<StockLedgerVO> ledger;
    private List<AuditLog> timeline;
}
