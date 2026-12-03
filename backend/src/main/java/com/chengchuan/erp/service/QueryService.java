package com.chengchuan.erp.service;

import com.chengchuan.erp.dto.PageQuery;
import com.chengchuan.erp.entity.*;
import com.chengchuan.erp.vo.*;

import java.util.List;

public interface QueryService {
    PageResult<MasterData> masters(PageQuery query);

    PageResult<Product> products(PageQuery query);

    PageResult<UserVO> users(PageQuery query);

    PageResult<AuditLog> audit(PageQuery query);

    PageResult<OrderVO> orders(PageQuery query);

    PageResult<PurchaseVO> purchases(PageQuery query);

    PageResult<InventoryVO> inventory(PageQuery query);

    PageResult<StockLedgerVO> ledger(PageQuery query);

    PageResult<InventoryOperationVO> operations(PageQuery query);

    PageResult<SkuMappingVO> mappings(PageQuery query);

    PageResult<ShipmentVO> shipments(PageQuery query);

    PageResult<ReturnVO> returns(PageQuery query);

    PageResult<SettlementVO> settlements(PageQuery query);

    LookupsVO lookups();

    OrderVO orderDetail(long id);

    PurchaseVO purchaseDetail(long id);

    ShipmentVO shipmentDetail(long id);

    ReturnVO returnDetail(long id);

    SettlementVO settlementDetail(long id);

    DashboardVO dashboard();

    ReportVO reports(PageQuery query);

    List<?> export(String resource, PageQuery query);
}
