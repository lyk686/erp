package com.chengchuan.erp.service.impl;

import static com.chengchuan.erp.common.BusinessRules.*;

import com.chengchuan.erp.common.CurrentActor;
import com.chengchuan.erp.dto.PaymentRequest;
import com.chengchuan.erp.entity.*;
import com.chengchuan.erp.mapper.*;
import com.chengchuan.erp.service.*;
import com.chengchuan.erp.vo.ActionResult;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class FinanceServiceImpl implements FinanceService {
    private final SettlementMapper settlementMapper;
    private final PaymentRecordMapper paymentMapper;
    private final SalesOrderMapper orderMapper;
    private final PurchaseOrderMapper purchaseMapper;
    private final AuditService audit;
    private final IdempotencyService idempotency;

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void create(
            String businessKey,
            String kind,
            String sourceNo,
            String rootType,
            long rootId,
            String partner,
            BigDecimal amount) {
        settlementMapper.insert(
                new Settlement()
                        .setDocNo(documentNo("JS"))
                        .setBizKey(businessKey)
                        .setKind(kind)
                        .setSourceNo(sourceNo)
                        .setRootType(rootType)
                        .setRootId(rootId)
                        .setPartner(partner)
                        .setAmount(amount)
                        .setPaid(BigDecimal.ZERO)
                        .setStatus(amount.signum() == 0 ? "SETTLED" : "OPEN"));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public ActionResult pay(long id, PaymentRequest request, String key) {
        return idempotency.execute(
                key,
                "settlements/" + id + "/payments",
                request,
                () -> {
                    Settlement initial = found(settlementMapper.selectById(id));
                    // 先锁原始业务单再锁台账，确保不同退款台账之间也共享退款总额上限。
                    if ("ORDER".equals(initial.getRootType()))
                        found(orderMapper.selectForUpdate(initial.getRootId()));
                    else found(purchaseMapper.selectForUpdate(initial.getRootId()));
                    Settlement settlement = found(settlementMapper.selectForUpdate(id));
                    require(request.amount().signum() > 0, "收付款金额必须大于0");
                    BigDecimal next = settlement.getPaid().add(request.amount());
                    require(next.compareTo(settlement.getAmount()) <= 0, "金额超过未结余额");
                    String kind = settlement.getKind();
                    if ("CUSTOMER_REFUND".equals(kind) || "SUPPLIER_REFUND".equals(kind)) {
                        String originalKind =
                                "CUSTOMER_REFUND".equals(kind) ? "RECEIVABLE" : "PAYABLE";
                        BigDecimal paid =
                                settlementMapper.sumPaid(
                                        settlement.getRootType(),
                                        settlement.getRootId(),
                                        originalKind);
                        BigDecimal refunded =
                                settlementMapper.sumPaid(
                                        settlement.getRootType(), settlement.getRootId(), kind);
                        require(
                                request.amount().compareTo(paid.subtract(refunded)) <= 0,
                                "退款超过原业务实际已收/已付净额，请先核对原单收付款");
                    }
                    paymentMapper.insert(
                            new PaymentRecord()
                                    .setSettlementId(id)
                                    .setAmount(request.amount())
                                    .setMethod(request.method())
                                    .setReferenceNo(request.referenceNo())
                                    .setNotes(request.notes())
                                    .setActor(CurrentActor.username()));
                    settlement
                            .setPaid(next)
                            .setStatus(
                                    next.compareTo(settlement.getAmount()) == 0
                                            ? "SETTLED"
                                            : "PARTIAL");
                    settlementMapper.updateById(settlement);
                    audit.record(
                            "登记收付款",
                            "SETTLEMENT",
                            settlement.getDocNo(),
                            kind + " / " + request.amount() + " / 来源 " + settlement.getSourceNo());
                    return new ActionResult(id, null, null, next);
                });
    }
}
