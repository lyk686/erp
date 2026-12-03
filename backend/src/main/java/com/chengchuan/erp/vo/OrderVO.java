package com.chengchuan.erp.vo;

import com.chengchuan.erp.entity.*;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class OrderVO extends SalesOrder {
    private String customerName;
    private String shopName;
    private String warehouseName;
    private List<OrderLineVO> lines;
    private List<Shipment> shipments;
    private List<AfterSale> returns;
    private List<Settlement> settlements;
    private List<StockLedgerVO> ledger;
    private List<AuditLog> timeline;
}
