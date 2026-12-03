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
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ReturnServiceImpl implements ReturnService {
    private final AfterSaleMapper returnMapper;
    private final AfterSaleLineMapper returnLineMapper;
    private final SalesOrderMapper orderMapper;
    private final SalesLineMapper salesLineMapper;
    private final InventoryService inventory;
    private final CatalogService catalog;
    private final FinanceService finance;
    private final IdempotencyService idempotency;
    private final AuditService audit;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ActionResult create(ReturnCreateRequest request, String key) {
        return idempotency.execute(
                key,
                "returns",
                request,
                () -> {
                    SalesOrder order = found(orderMapper.selectForUpdate(request.orderId()));
                    state(order.getStatus(), "SHIPPED", "COMPLETED");
                    Set<Long> seen = new HashSet<>();
                    List<AfterSaleLine> lines = new ArrayList<>();
                    BigDecimal amount = BigDecimal.ZERO;
                    for (ReceiptLineRequest item : request.lines()) {
                        require(seen.add(item.lineId()), "售后行重复");
                        SalesLine salesLine = found(salesLineMapper.selectById(item.lineId()));
                        require(salesLine.getOrderId().equals(order.getId()), "售后明细不属于该销售订单");
                        require(
                                item.qty()
                                        <= salesLine.getQty()
                                                - returnLineMapper.countRequested(
                                                        salesLine.getId()),
                                "申请数量超过剩余可退数量");
                        lines.add(
                                new AfterSaleLine()
                                        .setSalesLineId(salesLine.getId())
                                        .setProductId(salesLine.getProductId())
                                        .setSku(salesLine.getSku())
                                        .setProductName(salesLine.getProductName())
                                        .setPrice(salesLine.getPrice())
                                        .setQty(item.qty())
                                        .setGoodQty(0)
                                        .setDamagedQty(0));
                        amount =
                                amount.add(
                                        salesLine
                                                .getPrice()
                                                .multiply(BigDecimal.valueOf(item.qty())));
                    }
                    AfterSale returned =
                            new AfterSale()
                                    .setDocNo(documentNo("SH"))
                                    .setOrderId(order.getId())
                                    .setStatus("REQUESTED")
                                    .setReason(request.reason())
                                    .setAmount(amount);
                    returnMapper.insert(returned);
                    for (AfterSaleLine line : lines)
                        returnLineMapper.insert(line.setReturnId(returned.getId()));
                    audit.record("申请售后", "ORDER", order.getDocNo(), "售后单 " + returned.getDocNo());
                    audit.record("创建售后单", "RETURN", returned.getDocNo(), "来源 " + order.getDocNo());
                    return ActionResult.document(returned.getId(), returned.getDocNo());
                });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ActionResult approve(long id, String key) {
        return idempotency.execute(key, "returns/" + id + "/approve", null, () -> review(id, true));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ActionResult reject(long id, String key) {
        return idempotency.execute(key, "returns/" + id + "/reject", null, () -> review(id, false));
    }

    private ActionResult review(long id, boolean approved) {
        AfterSale returned = found(returnMapper.selectForUpdate(id));
        state(returned.getStatus(), "REQUESTED");
        returnMapper.updateById(returned.setStatus(approved ? "APPROVED" : "REJECTED"));
        audit.record(
                approved ? "批准售后" : "拒绝售后",
                "RETURN",
                returned.getDocNo(),
                approved ? "等待仓库验收" : "释放可退额度");
        return ActionResult.of(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ActionResult receive(long id, ReturnReceiveRequest request, String key) {
        return idempotency.execute(
                key,
                "returns/" + id + "/receive",
                request,
                () -> {
                    AfterSale initial = found(returnMapper.selectById(id));
                    SalesOrder order = found(orderMapper.selectForUpdate(initial.getOrderId()));
                    AfterSale returned = found(returnMapper.selectForUpdate(id));
                    state(returned.getStatus(), "APPROVED");
                    List<AfterSaleLine> lines = returnLineMapper.selectByReturn(id);
                    Map<Long, ReturnInspectionLineRequest> inspections = new HashMap<>();
                    for (ReturnInspectionLineRequest line : request.lines()) {
                        require(inspections.put(line.lineId(), line) == null, "验收行重复");
                    }
                    require(inspections.size() == lines.size(), "必须逐行填写整张售后单的验收数量");
                    for (AfterSaleLine line : lines) {
                        ReturnInspectionLineRequest inspection = inspections.get(line.getId());
                        require(inspection != null, "验收明细不属于该售后单");
                        require(
                                (long) inspection.goodQty() + inspection.damagedQty()
                                        == line.getQty(),
                                "良品+报损必须等于申请数量");
                        if (inspection.goodQty() > 0) {
                            inventory.change(
                                    order.getWarehouseId(),
                                    line.getProductId(),
                                    inspection.goodQty(),
                                    0,
                                    "SALES_RETURN",
                                    returned.getDocNo(),
                                    "售后良品入库，报损 " + inspection.damagedQty());
                        }
                        returnLineMapper.updateById(
                                line.setGoodQty(inspection.goodQty())
                                        .setDamagedQty(inspection.damagedQty()));
                    }
                    returnMapper.updateById(
                            returned.setStatus("RECEIVED").setReceivedAt(LocalDateTime.now()));
                    finance.create(
                            "RETURN:" + id,
                            "CUSTOMER_REFUND",
                            returned.getDocNo(),
                            "ORDER",
                            order.getId(),
                            catalog.requireMaster(order.getCustomerId(), "CUSTOMER", false)
                                    .getName(),
                            returned.getAmount());
                    audit.record("售后验收", "RETURN", returned.getDocNo(), "良品入库，报损不增加库存；生成退款应付");
                    audit.record("售后验收完成", "ORDER", order.getDocNo(), returned.getDocNo());
                    return ActionResult.of(id);
                });
    }
}
