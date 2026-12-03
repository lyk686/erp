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

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class ShipmentServiceImpl implements ShipmentService {
    private final ShipmentMapper shipmentMapper;
    private final SalesOrderMapper orderMapper;
    private final SalesLineMapper lineMapper;
    private final TrackingEventMapper trackingMapper;
    private final CatalogService catalog;
    private final InventoryService inventory;
    private final FinanceService finance;
    private final AuditService audit;
    private final IdempotencyService idempotency;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ActionResult pick(long id, String key) {
        return idempotency.execute(
                key,
                "shipments/" + id + "/pick",
                null,
                () -> {
                    Shipment initial = found(shipmentMapper.selectById(id));
                    SalesOrder order = found(orderMapper.selectForUpdate(initial.getOrderId()));
                    Shipment shipment = found(shipmentMapper.selectForUpdate(id));
                    state(order.getStatus(), "APPROVED");
                    state(shipment.getStatus(), "PENDING");
                    shipmentMapper.updateById(shipment.setStatus("PICKED"));
                    orderMapper.updateById(order.setStatus("PICKED"));
                    audit.record("确认拣货", "ORDER", order.getDocNo(), "发货单 " + shipment.getDocNo());
                    return ActionResult.of(id);
                });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ActionResult ship(long id, ShipmentRequest request, String key) {
        return idempotency.execute(
                key,
                "shipments/" + id + "/ship",
                request,
                () -> {
                    Shipment initial = found(shipmentMapper.selectById(id));
                    SalesOrder order = found(orderMapper.selectForUpdate(initial.getOrderId()));
                    Shipment shipment = found(shipmentMapper.selectForUpdate(id));
                    state(order.getStatus(), "PICKED");
                    state(shipment.getStatus(), "PICKED");
                    catalog.requireMaster(request.channelId(), "CHANNEL", true);
                    for (SalesLine line : lineMapper.selectByOrder(order.getId())) {
                        inventory.change(
                                order.getWarehouseId(),
                                line.getProductId(),
                                -line.getQty(),
                                -line.getQty(),
                                "SHIP",
                                order.getDocNo(),
                                "发货单 " + shipment.getDocNo());
                    }
                    shipmentMapper.updateById(
                            shipment.setStatus("SHIPPED")
                                    .setChannelId(request.channelId())
                                    .setTrackingNo(request.trackingNo()));
                    orderMapper.updateById(
                            order.setStatus("SHIPPED").setShippedAt(LocalDateTime.now()));
                    trackingMapper.insert(
                            new TrackingEvent()
                                    .setShipmentId(id)
                                    .setStatus("SHIPPED")
                                    .setDescription("模拟：仓库已出库，等待承运商揽收"));
                    finance.create(
                            "ORDER:" + order.getId(),
                            "RECEIVABLE",
                            order.getDocNo(),
                            "ORDER",
                            order.getId(),
                            catalog.requireMaster(order.getCustomerId(), "CUSTOMER", false)
                                    .getName(),
                            order.getTotal());
                    audit.record(
                            "出库发货",
                            "ORDER",
                            order.getDocNo(),
                            "扣减实际及预占库存 / 物流单号 " + request.trackingNo());
                    return ActionResult.of(id);
                });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ActionResult track(long id, TrackingRequest request, String key) {
        return idempotency.execute(
                key,
                "shipments/" + id + "/track",
                request,
                () -> {
                    Shipment initial = found(shipmentMapper.selectById(id));
                    SalesOrder order = found(orderMapper.selectForUpdate(initial.getOrderId()));
                    Shipment shipment = found(shipmentMapper.selectForUpdate(id));
                    if ("IN_TRANSIT".equals(request.status()))
                        state(shipment.getStatus(), "SHIPPED");
                    else state(shipment.getStatus(), "IN_TRANSIT");
                    shipmentMapper.updateById(shipment.setStatus(request.status()));
                    trackingMapper.insert(
                            new TrackingEvent()
                                    .setShipmentId(id)
                                    .setStatus(request.status())
                                    .setDescription("模拟：" + request.description()));
                    if ("DELIVERED".equals(request.status()))
                        orderMapper.updateById(order.setStatus("COMPLETED"));
                    audit.record("模拟物流回传", "ORDER", order.getDocNo(), request.status());
                    return ActionResult.of(id);
                });
    }
}
