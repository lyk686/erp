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
public class PurchaseServiceImpl implements PurchaseService {
    private final PurchaseOrderMapper purchaseMapper;
    private final PurchaseLineMapper lineMapper;
    private final GoodsReceiptMapper receiptMapper;
    private final ReceiptLineMapper receiptLineMapper;
    private final PurchaseReturnMapper returnMapper;
    private final CatalogService catalog;
    private final InventoryService inventory;
    private final FinanceService finance;
    private final IdempotencyService idempotency;
    private final AuditService audit;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ActionResult create(PurchaseCreateRequest request, String key) {
        return idempotency.execute(
                key,
                "purchases",
                request,
                () -> {
                    catalog.requireMaster(request.supplierId(), "SUPPLIER", true);
                    catalog.requireMaster(request.warehouseId(), "WAREHOUSE", true);
                    Set<Long> products = new HashSet<>();
                    List<PurchaseLine> lines = new ArrayList<>();
                    BigDecimal amount = BigDecimal.ZERO;
                    for (OrderLineRequest item : request.lines()) {
                        require(products.add(item.productId()), "同一商品请合并为一行");
                        Product product = catalog.requireProduct(item.productId(), true);
                        lines.add(
                                new PurchaseLine()
                                        .setProductId(product.getId())
                                        .setSku(product.getCode())
                                        .setProductName(product.getName())
                                        .setQty(item.qty())
                                        .setPrice(item.price())
                                        .setReceived(0)
                                        .setReturned(0));
                        amount = amount.add(item.price().multiply(BigDecimal.valueOf(item.qty())));
                    }
                    total(amount);
                    PurchaseOrder purchase =
                            new PurchaseOrder()
                                    .setDocNo(documentNo("CG"))
                                    .setSupplierId(request.supplierId())
                                    .setWarehouseId(request.warehouseId())
                                    .setStatus("DRAFT")
                                    .setTotal(amount)
                                    .setExpectedDate(
                                            request.expectedDate() == null
                                                    ? ""
                                                    : request.expectedDate().toString())
                                    .setNotes(request.notes());
                    purchaseMapper.insert(purchase);
                    for (PurchaseLine line : lines)
                        lineMapper.insert(line.setPurchaseId(purchase.getId()));
                    audit.record("创建采购单", "PURCHASE", purchase.getDocNo(), "采购金额 " + amount);
                    return ActionResult.document(purchase.getId(), purchase.getDocNo());
                });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ActionResult approve(long id, String key) {
        return idempotency.execute(
                key,
                "purchases/" + id + "/approve",
                null,
                () -> {
                    PurchaseOrder purchase = found(purchaseMapper.selectForUpdate(id));
                    state(purchase.getStatus(), "DRAFT");
                    purchaseMapper.updateById(purchase.setStatus("APPROVED"));
                    audit.record("审核采购单", "PURCHASE", purchase.getDocNo(), "待收货，不改变库存");
                    return ActionResult.of(id);
                });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ActionResult cancel(long id, String key) {
        return idempotency.execute(
                key,
                "purchases/" + id + "/cancel",
                null,
                () -> {
                    PurchaseOrder purchase = found(purchaseMapper.selectForUpdate(id));
                    state(purchase.getStatus(), "DRAFT", "APPROVED");
                    purchaseMapper.updateById(purchase.setStatus("CANCELLED"));
                    audit.record("取消采购单", "PURCHASE", purchase.getDocNo(), "未收货采购取消");
                    return ActionResult.of(id);
                });
    }

    private record ReceiptItem(PurchaseLine line, int quantity) {}

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ActionResult receive(long id, PurchaseReceiveRequest request, String key) {
        return idempotency.execute(
                key,
                "purchases/" + id + "/receive",
                request,
                () -> {
                    PurchaseOrder purchase = found(purchaseMapper.selectForUpdate(id));
                    state(purchase.getStatus(), "APPROVED", "PARTIAL");
                    Set<Long> seen = new HashSet<>();
                    List<ReceiptItem> selected = new ArrayList<>();
                    BigDecimal amount = BigDecimal.ZERO;
                    for (ReceiptLineRequest item : request.lines()) {
                        require(seen.add(item.lineId()), "收货行重复");
                        PurchaseLine line = found(lineMapper.selectById(item.lineId()));
                        require(line.getPurchaseId() == id, "收货明细不属于该采购单");
                        require(item.qty() <= line.getQty() - line.getReceived(), "到货数量超过剩余可收数量");
                        amount =
                                amount.add(
                                        line.getPrice().multiply(BigDecimal.valueOf(item.qty())));
                        selected.add(new ReceiptItem(line, item.qty()));
                    }
                    GoodsReceipt receipt =
                            new GoodsReceipt()
                                    .setDocNo(documentNo("RK"))
                                    .setPurchaseId(id)
                                    .setAmount(amount);
                    receiptMapper.insert(receipt);
                    selected.sort(Comparator.comparing(item -> item.line().getProductId()));
                    for (ReceiptItem item : selected) {
                        PurchaseLine line = item.line();
                        inventory.change(
                                purchase.getWarehouseId(),
                                line.getProductId(),
                                item.quantity(),
                                0,
                                "PURCHASE_IN",
                                receipt.getDocNo(),
                                "采购 " + purchase.getDocNo());
                        lineMapper.updateById(
                                line.setReceived(line.getReceived() + item.quantity()));
                        receiptLineMapper.insert(
                                new ReceiptLine()
                                        .setReceiptId(receipt.getId())
                                        .setPurchaseLineId(line.getId())
                                        .setQty(item.quantity()));
                    }
                    purchaseMapper.updateById(
                            purchase.setStatus(
                                    lineMapper.countUnreceived(id) == 0 ? "RECEIVED" : "PARTIAL"));
                    String partner =
                            catalog.requireMaster(purchase.getSupplierId(), "SUPPLIER", false)
                                    .getName();
                    finance.create(
                            "RECEIPT:" + receipt.getId(),
                            "PAYABLE",
                            receipt.getDocNo(),
                            "PURCHASE",
                            id,
                            partner,
                            amount);
                    audit.record(
                            "采购收货",
                            "PURCHASE",
                            purchase.getDocNo(),
                            "入库单 " + receipt.getDocNo() + "，实收金额 " + amount);
                    audit.record(
                            "收货入库", "RECEIPT", receipt.getDocNo(), "来源 " + purchase.getDocNo());
                    return ActionResult.document(id, receipt.getDocNo());
                });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ActionResult returnGoods(long id, PurchaseReturnRequest request, String key) {
        return idempotency.execute(
                key,
                "purchases/" + id + "/return",
                request,
                () -> {
                    PurchaseOrder purchase = found(purchaseMapper.selectForUpdate(id));
                    state(purchase.getStatus(), "PARTIAL", "RECEIVED");
                    PurchaseLine line = found(lineMapper.selectById(request.lineId()));
                    require(line.getPurchaseId() == id, "退货明细不属于该采购单");
                    require(
                            request.qty() <= line.getReceived() - line.getReturned(),
                            "退货数量超过净实收数量");
                    String no = documentNo("CT");
                    BigDecimal amount = line.getPrice().multiply(BigDecimal.valueOf(request.qty()));
                    inventory.change(
                            purchase.getWarehouseId(),
                            line.getProductId(),
                            -request.qty(),
                            0,
                            "PURCHASE_RETURN",
                            no,
                            request.reason());
                    lineMapper.updateById(line.setReturned(line.getReturned() + request.qty()));
                    PurchaseReturn returned =
                            new PurchaseReturn()
                                    .setDocNo(no)
                                    .setPurchaseId(id)
                                    .setPurchaseLineId(line.getId())
                                    .setQty(request.qty())
                                    .setAmount(amount)
                                    .setReason(request.reason());
                    returnMapper.insert(returned);
                    finance.create(
                            "PURCHASE_RETURN:" + returned.getId(),
                            "SUPPLIER_REFUND",
                            no,
                            "PURCHASE",
                            id,
                            catalog.requireMaster(purchase.getSupplierId(), "SUPPLIER", false)
                                    .getName(),
                            amount);
                    audit.record(
                            "采购退货",
                            "PURCHASE",
                            purchase.getDocNo(),
                            no + " / 数量 " + request.qty() + " / " + request.reason());
                    return ActionResult.document(id, no);
                });
    }
}
