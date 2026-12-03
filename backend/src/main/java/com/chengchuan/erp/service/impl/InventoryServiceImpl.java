package com.chengchuan.erp.service.impl;

import static com.chengchuan.erp.common.BusinessRules.*;

import com.chengchuan.erp.common.CurrentActor;
import com.chengchuan.erp.dto.*;
import com.chengchuan.erp.entity.*;
import com.chengchuan.erp.mapper.*;
import com.chengchuan.erp.service.*;
import com.chengchuan.erp.vo.ActionResult;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

@Service
@RequiredArgsConstructor
public class InventoryServiceImpl implements InventoryService {
    private final InventoryMapper inventoryMapper;
    private final StockLedgerMapper ledgerMapper;
    private final InventoryOperationMapper operationMapper;
    private final CatalogService catalog;
    private final AuditService audit;
    private final IdempotencyService idempotency;

    /** 库存余额、流水和调用方单据共享事务，必须保证实际库存 >= 预占库存 >= 0。 */
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void change(
            long warehouseId,
            long productId,
            int handDelta,
            int reservedDelta,
            String action,
            String sourceNo,
            String reason) {
        Inventory balance = found(inventoryMapper.selectBalanceForUpdate(warehouseId, productId));
        long hand = (long) balance.getOnHand() + handDelta;
        long reserved = (long) balance.getReserved() + reservedDelta;
        require(
                hand >= reserved && reserved >= 0 && hand <= 100000000,
                "库存不足或调整后低于预占库存，SKU ID="
                        + productId
                        + "，可用="
                        + (balance.getOnHand() - balance.getReserved()));
        require(
                inventoryMapper.changeBalance(balance.getId(), handDelta, reservedDelta) == 1,
                "库存已变化，请刷新重试");
        ledgerMapper.insert(
                new StockLedger()
                        .setWarehouseId(warehouseId)
                        .setProductId(productId)
                        .setAction(action)
                        .setSourceNo(sourceNo)
                        .setBeforeHand(balance.getOnHand())
                        .setAfterHand((int) hand)
                        .setBeforeReserved(balance.getReserved())
                        .setAfterReserved((int) reserved)
                        .setReason(reason)
                        .setActor(CurrentActor.username()));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ActionResult count(InventoryCountRequest request, String key) {
        return idempotency.execute(
                key,
                "inventory/count",
                request,
                () -> {
                    catalog.requireMaster(request.warehouseId(), "WAREHOUSE", true);
                    catalog.requireProduct(request.productId(), true);
                    Inventory balance =
                            found(
                                    inventoryMapper.selectBalanceForUpdate(
                                            request.warehouseId(), request.productId()));
                    String no = documentNo("PD");
                    change(
                            request.warehouseId(),
                            request.productId(),
                            request.qty() - balance.getOnHand(),
                            0,
                            "COUNT",
                            no,
                            request.reason());
                    InventoryOperation operation =
                            new InventoryOperation()
                                    .setDocNo(no)
                                    .setKind("COUNT")
                                    .setWarehouseId(request.warehouseId())
                                    .setProductId(request.productId())
                                    .setQty(request.qty())
                                    .setReason(request.reason())
                                    .setActor(CurrentActor.username());
                    operationMapper.insert(operation);
                    audit.record(
                            "库存盘点",
                            "INVENTORY",
                            no,
                            "盘点后实际库存 " + request.qty() + "；" + request.reason());
                    return ActionResult.document(operation.getId(), no);
                });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ActionResult transfer(InventoryTransferRequest request, String key) {
        return idempotency.execute(
                key,
                "inventory/transfer",
                request,
                () -> {
                    require(
                            !request.warehouseId().equals(request.targetWarehouseId()),
                            "来源仓库和目标仓库不能相同");
                    catalog.requireMaster(request.warehouseId(), "WAREHOUSE", true);
                    catalog.requireMaster(request.targetWarehouseId(), "WAREHOUSE", true);
                    catalog.requireProduct(request.productId(), true);
                    // 所有调拨按仓库 ID 升序锁定两边余额，避免反向调拨造成锁顺序颠倒。
                    inventoryMapper.selectBalanceForUpdate(
                            Math.min(request.warehouseId(), request.targetWarehouseId()),
                            request.productId());
                    inventoryMapper.selectBalanceForUpdate(
                            Math.max(request.warehouseId(), request.targetWarehouseId()),
                            request.productId());
                    String no = documentNo("DB");
                    change(
                            request.warehouseId(),
                            request.productId(),
                            -request.qty(),
                            0,
                            "TRANSFER_OUT",
                            no,
                            request.reason());
                    change(
                            request.targetWarehouseId(),
                            request.productId(),
                            request.qty(),
                            0,
                            "TRANSFER_IN",
                            no,
                            request.reason());
                    InventoryOperation operation =
                            new InventoryOperation()
                                    .setDocNo(no)
                                    .setKind("TRANSFER")
                                    .setWarehouseId(request.warehouseId())
                                    .setTargetWarehouseId(request.targetWarehouseId())
                                    .setProductId(request.productId())
                                    .setQty(request.qty())
                                    .setReason(request.reason())
                                    .setActor(CurrentActor.username());
                    operationMapper.insert(operation);
                    audit.record(
                            "仓库调拨",
                            "INVENTORY",
                            no,
                            request.warehouseId()
                                    + " -> "
                                    + request.targetWarehouseId()
                                    + "，数量 "
                                    + request.qty());
                    return ActionResult.document(operation.getId(), no);
                });
    }
}
