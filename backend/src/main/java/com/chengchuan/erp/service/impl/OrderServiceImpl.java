package com.chengchuan.erp.service.impl;

import static com.chengchuan.erp.common.BusinessRules.*;

import com.chengchuan.erp.dto.*;
import com.chengchuan.erp.entity.*;
import com.chengchuan.erp.mapper.*;
import com.chengchuan.erp.service.*;
import com.chengchuan.erp.vo.ActionResult;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {
    private final SalesOrderMapper orderMapper;
    private final SalesLineMapper lineMapper;
    private final ShipmentMapper shipmentMapper;
    private final MasterDataMapper masterMapper;
    private final SkuMappingMapper mappingMapper;
    private final CatalogService catalog;
    private final InventoryService inventory;
    private final IdempotencyService idempotency;
    private final AuditService audit;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ActionResult create(OrderCreateRequest request, String key) {
        return idempotency.execute(key, "orders", request, () -> createOrder(request, false));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ActionResult synchronize(OrderSyncRequest request, String key) {
        return idempotency.execute(
                key,
                "orders/sync",
                request,
                () -> {
                    found(masterMapper.selectForUpdate(request.shopId()));
                    SalesOrder existing =
                            orderMapper.selectByPlatformOrder(
                                    request.shopId(), request.externalNo());
                    if (existing != null)
                        return new ActionResult(existing.getId(), existing.getDocNo(), true, null);
                    List<OrderLineRequest> lines = new ArrayList<>();
                    for (SyncOrderLineRequest item : request.lines()) {
                        SkuMapping mapping =
                                mappingMapper.selectByShopSku(request.shopId(), item.externalSku());
                        require(mapping != null, "外部SKU未配置映射：" + item.externalSku());
                        lines.add(
                                new OrderLineRequest(
                                        mapping.getProductId(), item.qty(), item.price()));
                    }
                    return createOrder(
                            new OrderCreateRequest(
                                    request.customerId(),
                                    request.shopId(),
                                    request.warehouseId(),
                                    request.externalNo(),
                                    request.address(),
                                    request.notes(),
                                    lines),
                            true);
                });
    }

    private ActionResult createOrder(OrderCreateRequest request, boolean synchronizedOrder) {
        catalog.requireMaster(request.customerId(), "CUSTOMER", true);
        catalog.requireMaster(request.shopId(), "SHOP", true);
        catalog.requireMaster(request.warehouseId(), "WAREHOUSE", true);
        Set<Long> seen = new HashSet<>();
        List<SalesLine> lines = new ArrayList<>();
        BigDecimal amount = BigDecimal.ZERO;
        for (OrderLineRequest item : request.lines()) {
            require(seen.add(item.productId()), "同一商品请合并为一行");
            Product product = catalog.requireProduct(item.productId(), true);
            lines.add(
                    new SalesLine()
                            .setProductId(product.getId())
                            .setSku(product.getCode())
                            .setProductName(product.getName())
                            .setQty(item.qty())
                            .setPrice(item.price()));
            amount = amount.add(item.price().multiply(BigDecimal.valueOf(item.qty())));
        }
        total(amount);
        SalesOrder order =
                new SalesOrder()
                        .setDocNo(documentNo("XS"))
                        .setCustomerId(request.customerId())
                        .setShopId(request.shopId())
                        .setWarehouseId(request.warehouseId())
                        .setExternalNo(request.externalNo())
                        .setAddress(request.address())
                        .setNotes(request.notes())
                        .setStatus("PENDING")
                        .setTotal(amount);
        orderMapper.insert(order);
        for (SalesLine line : lines) lineMapper.insert(line.setOrderId(order.getId()));
        audit.record(
                synchronizedOrder ? "模拟平台同步" : "创建销售订单",
                "ORDER",
                order.getDocNo(),
                "平台单号 " + order.getExternalNo() + " / 金额 " + amount);
        return ActionResult.document(order.getId(), order.getDocNo());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ActionResult approve(long id, String key) {
        return idempotency.execute(
                key,
                "orders/" + id + "/approve",
                null,
                () -> {
                    SalesOrder order = found(orderMapper.selectForUpdate(id));
                    state(order.getStatus(), "PENDING");
                    // Mapper 按商品ID排序返回明细，多行预占的锁定顺序保持一致。
                    for (SalesLine line : lineMapper.selectByOrder(id)) {
                        inventory.change(
                                order.getWarehouseId(),
                                line.getProductId(),
                                0,
                                line.getQty(),
                                "RESERVE",
                                order.getDocNo(),
                                "审核订单预占");
                    }
                    orderMapper.updateById(order.setStatus("APPROVED"));
                    shipmentMapper.insert(
                            new Shipment()
                                    .setDocNo(documentNo("FH"))
                                    .setOrderId(id)
                                    .setStatus("PENDING"));
                    audit.record("审核订单", "ORDER", order.getDocNo(), "预占库存，创建发货任务");
                    return ActionResult.of(id);
                });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ActionResult cancel(long id, String key) {
        return idempotency.execute(
                key,
                "orders/" + id + "/cancel",
                null,
                () -> {
                    SalesOrder order = found(orderMapper.selectForUpdate(id));
                    state(order.getStatus(), "PENDING", "APPROVED", "PICKED");
                    if (!"PENDING".equals(order.getStatus())) {
                        for (SalesLine line : lineMapper.selectByOrder(id)) {
                            inventory.change(
                                    order.getWarehouseId(),
                                    line.getProductId(),
                                    0,
                                    -line.getQty(),
                                    "RELEASE",
                                    order.getDocNo(),
                                    "取消订单释放预占");
                        }
                    }
                    orderMapper.updateById(order.setStatus("CANCELLED"));
                    shipmentMapper.cancelByOrder(id);
                    audit.record("取消订单", "ORDER", order.getDocNo(), "已释放原预占（如有）");
                    return ActionResult.of(id);
                });
    }
}
