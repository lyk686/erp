package com.chengchuan.erp.service.impl;

import static com.chengchuan.erp.common.BusinessRules.*;

import com.chengchuan.erp.dto.PageQuery;
import com.chengchuan.erp.entity.*;
import com.chengchuan.erp.mapper.*;
import com.chengchuan.erp.service.QueryService;
import com.chengchuan.erp.vo.*;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class QueryServiceImpl implements QueryService {
    private final AfterSaleMapper afterSaleMapper;
    private final AfterSaleLineMapper afterSaleLineMapper;
    private final AppUserMapper appUserMapper;
    private final AuditLogMapper auditLogMapper;
    private final GoodsReceiptMapper goodsReceiptMapper;
    private final InventoryMapper inventoryMapper;
    private final InventoryOperationMapper inventoryOperationMapper;
    private final MasterDataMapper masterDataMapper;
    private final PaymentRecordMapper paymentRecordMapper;
    private final ProductMapper productMapper;
    private final PurchaseLineMapper purchaseLineMapper;
    private final PurchaseOrderMapper purchaseOrderMapper;
    private final PurchaseReturnMapper purchaseReturnMapper;
    private final SalesLineMapper salesLineMapper;
    private final SalesOrderMapper salesOrderMapper;
    private final SettlementMapper settlementMapper;
    private final ShipmentMapper shipmentMapper;
    private final SkuMappingMapper skuMappingMapper;
    private final StockLedgerMapper stockLedgerMapper;
    private final TrackingEventMapper trackingEventMapper;
    private final DashboardMapper dashboardMapper;
    private final com.chengchuan.erp.security.AccessPolicy accessPolicy;

    @Override
    public PageResult<MasterData> masters(PageQuery query) {
        query.validateDates();
        return new PageResult<>(
                masterDataMapper.selectPageRows(query, query.getSize(), query.getOffset()),
                masterDataMapper.countPageRows(query),
                query.getPage(),
                query.getSize());
    }

    @Override
    public PageResult<Product> products(PageQuery query) {
        query.validateDates();
        return new PageResult<>(
                productMapper.selectPageRows(query, query.getSize(), query.getOffset()),
                productMapper.countPageRows(query),
                query.getPage(),
                query.getSize());
    }

    @Override
    public PageResult<UserVO> users(PageQuery query) {
        query.validateDates();
        return new PageResult<>(
                appUserMapper.selectPageRows(query, query.getSize(), query.getOffset()),
                appUserMapper.countPageRows(query),
                query.getPage(),
                query.getSize());
    }

    @Override
    public PageResult<AuditLog> audit(PageQuery query) {
        query.validateDates();
        return new PageResult<>(
                auditLogMapper.selectPageRows(query, query.getSize(), query.getOffset()),
                auditLogMapper.countPageRows(query),
                query.getPage(),
                query.getSize());
    }

    @Override
    public PageResult<OrderVO> orders(PageQuery query) {
        query.validateDates();
        return new PageResult<>(
                salesOrderMapper.selectPageRows(query, query.getSize(), query.getOffset()),
                salesOrderMapper.countPageRows(query),
                query.getPage(),
                query.getSize());
    }

    @Override
    public PageResult<PurchaseVO> purchases(PageQuery query) {
        query.validateDates();
        return new PageResult<>(
                purchaseOrderMapper.selectPageRows(query, query.getSize(), query.getOffset()),
                purchaseOrderMapper.countPageRows(query),
                query.getPage(),
                query.getSize());
    }

    @Override
    public PageResult<InventoryVO> inventory(PageQuery query) {
        query.validateDates();
        return new PageResult<>(
                inventoryMapper.selectPageRows(query, query.getSize(), query.getOffset()),
                inventoryMapper.countPageRows(query),
                query.getPage(),
                query.getSize());
    }

    @Override
    public PageResult<StockLedgerVO> ledger(PageQuery query) {
        query.validateDates();
        return new PageResult<>(
                stockLedgerMapper.selectPageRows(query, query.getSize(), query.getOffset()),
                stockLedgerMapper.countPageRows(query),
                query.getPage(),
                query.getSize());
    }

    @Override
    public PageResult<InventoryOperationVO> operations(PageQuery query) {
        query.validateDates();
        return new PageResult<>(
                inventoryOperationMapper.selectPageRows(query, query.getSize(), query.getOffset()),
                inventoryOperationMapper.countPageRows(query),
                query.getPage(),
                query.getSize());
    }

    @Override
    public PageResult<SkuMappingVO> mappings(PageQuery query) {
        query.validateDates();
        return new PageResult<>(
                skuMappingMapper.selectPageRows(query, query.getSize(), query.getOffset()),
                skuMappingMapper.countPageRows(query),
                query.getPage(),
                query.getSize());
    }

    @Override
    public PageResult<ShipmentVO> shipments(PageQuery query) {
        query.validateDates();
        return new PageResult<>(
                shipmentMapper.selectPageRows(query, query.getSize(), query.getOffset()),
                shipmentMapper.countPageRows(query),
                query.getPage(),
                query.getSize());
    }

    @Override
    public PageResult<ReturnVO> returns(PageQuery query) {
        query.validateDates();
        return new PageResult<>(
                afterSaleMapper.selectPageRows(query, query.getSize(), query.getOffset()),
                afterSaleMapper.countPageRows(query),
                query.getPage(),
                query.getSize());
    }

    @Override
    public PageResult<SettlementVO> settlements(PageQuery query) {
        query.validateDates();
        return new PageResult<>(
                settlementMapper.selectPageRows(query, query.getSize(), query.getOffset()),
                settlementMapper.countPageRows(query),
                query.getPage(),
                query.getSize());
    }

    @Override
    public LookupsVO lookups() {
        Set<String> kinds = accessPolicy.lookupKinds();
        var masters = masterDataMapper.selectList(null).stream()
                .filter(item -> kinds.contains(item.getKind()))
                .map(item -> new MasterLookupVO(item.getId(), item.getKind(), item.getCode(), item.getName(), item.getActive()))
                .toList();
        boolean costs = Set.of("ADMIN", "BUYER", "VIEWER").contains(accessPolicy.currentRole());
        boolean sales = accessPolicy.canRead("orders");
        var products = kinds.isEmpty() ? List.<ProductLookupVO>of() : productMapper.selectList(null).stream()
                .map(item -> new ProductLookupVO(item.getId(), item.getCode(), item.getName(), item.getActive(),
                        costs ? item.getPurchasePrice() : null, sales ? item.getSalePrice() : null)).toList();
        return new LookupsVO(masters, products,
                accessPolicy.canRead("mappings") ? skuMappingMapper.selectList(null) : List.of());
    }

    @Override
    public OrderVO orderDetail(long id) {
        OrderVO order = found(salesOrderMapper.selectView(id));
        order.setLines(salesLineMapper.selectDetailLines(id));
        order.setShipments(accessPolicy.canRead("shipments") ? shipmentMapper.selectByOrder(id) : null);
        order.setReturns(accessPolicy.canRead("returns") ? afterSaleMapper.selectByOrder(id) : null);
        order.setSettlements(accessPolicy.canRead("settlements") ? settlementMapper.selectByRoot("ORDER", id) : null);
        order.setLedger(accessPolicy.canRead("ledger") ? stockLedgerMapper.selectForOrder(id, order.getDocNo()) : null);
        order.setTimeline(auditLogMapper.selectByObjectNo(order.getDocNo()));
        return order;
    }

    @Override
    public PurchaseVO purchaseDetail(long id) {
        PurchaseVO purchase = found(purchaseOrderMapper.selectView(id));
        purchase.setLines(purchaseLineMapper.selectByPurchase(id));
        purchase.setReceipts(goodsReceiptMapper.selectByPurchase(id));
        purchase.setPurchaseReturns(purchaseReturnMapper.selectByPurchase(id));
        purchase.setSettlements(accessPolicy.canRead("settlements") ? settlementMapper.selectByRoot("PURCHASE", id) : null);
        purchase.setLedger(stockLedgerMapper.selectForPurchase(id));
        purchase.setTimeline(auditLogMapper.selectByObjectNo(purchase.getDocNo()));
        return purchase;
    }

    @Override
    public ShipmentVO shipmentDetail(long id) {
        ShipmentVO shipment = found(shipmentMapper.selectView(id));
        shipment.setLines(salesLineMapper.selectByOrder(shipment.getOrderId()));
        shipment.setTracking(trackingEventMapper.selectByShipment(id));
        shipment.setTimeline(auditLogMapper.selectByObjectNo(shipment.getOrderNo()));
        return shipment;
    }

    @Override
    public ReturnVO returnDetail(long id) {
        ReturnVO returned = found(afterSaleMapper.selectView(id));
        returned.setLines(afterSaleLineMapper.selectByReturn(id));
        returned.setSettlements(accessPolicy.canRead("settlements") ? settlementMapper.selectBySource(returned.getDocNo()) : null);
        returned.setTimeline(auditLogMapper.selectByObjectNo(returned.getDocNo()));
        return returned;
    }

    @Override
    public SettlementVO settlementDetail(long id) {
        SettlementVO settlement = found(settlementMapper.selectView(id));
        settlement.setPayments(paymentRecordMapper.selectBySettlement(id));
        settlement.setTimeline(auditLogMapper.selectByObjectNo(settlement.getDocNo()));
        return settlement;
    }

    @Override
    public DashboardVO dashboard() {
        DashboardVO dashboard = new DashboardVO();
        dashboard.setNetSales(
                dashboardMapper.grossSalesAll().subtract(dashboardMapper.returnedSalesAll()));
        dashboard.setPendingOrders(dashboardMapper.pendingOrders());
        dashboard.setPendingShipments(dashboardMapper.pendingShipments());
        dashboard.setLowStock(dashboardMapper.lowStock());
        dashboard.setReceivable(dashboardMapper.receivable());
        dashboard.setPayable(dashboardMapper.payable());
        List<TrendVO> trend = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate day = LocalDate.now().minusDays(i);
            trend.add(
                    new TrendVO(
                            day.toString(),
                            dashboardMapper.salesInRange(
                                    day.atStartOfDay(), day.plusDays(1).atStartOfDay())));
        }
        dashboard.setTrend(trend);
        dashboard.setRecentOrders(salesOrderMapper.selectPageRows(new PageQuery(), 6, 0));
        dashboard.setRecentActivity(auditLogMapper.selectRecentBusiness());
        return dashboard;
    }

    @Override
    public List<?> export(String resource, PageQuery query) {
        query.validateDates();
        return switch (resource) {
            case "masters" -> masterDataMapper.selectPageRows(query, 50000, 0);
            case "products" -> productMapper.selectPageRows(query, 50000, 0);
            case "users" -> appUserMapper.selectPageRows(query, 50000, 0);
            case "audit" -> auditLogMapper.selectPageRows(query, 50000, 0);
            case "orders" -> salesOrderMapper.selectPageRows(query, 50000, 0);
            case "purchases" -> purchaseOrderMapper.selectPageRows(query, 50000, 0);
            case "inventory" -> inventoryMapper.selectPageRows(query, 50000, 0);
            case "ledger" -> stockLedgerMapper.selectPageRows(query, 50000, 0);
            case "operations" -> inventoryOperationMapper.selectPageRows(query, 50000, 0);
            case "mappings" -> skuMappingMapper.selectPageRows(query, 50000, 0);
            case "shipments" -> shipmentMapper.selectPageRows(query, 50000, 0);
            case "returns" -> afterSaleMapper.selectPageRows(query, 50000, 0);
            case "settlements" -> settlementMapper.selectPageRows(query, 50000, 0);
            default -> throw new com.chengchuan.erp.common.BusinessException(404, "资源不存在");
        };
    }
}
