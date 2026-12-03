package com.chengchuan.erp.mapper;

import com.chengchuan.erp.vo.*;

import org.apache.ibatis.annotations.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface ReportMapper {
    @Select("SELECT COALESCE(SUM(total),0) FROM sales_order WHERE shipped_at IS NOT NULL")
    BigDecimal grossSalesAll();

    @Select("SELECT COALESCE(SUM(amount),0) FROM after_sale WHERE status='RECEIVED'")
    BigDecimal returnedSalesAll();

    @Select("SELECT COUNT(*) FROM sales_order WHERE status='PENDING'")
    long pendingOrders();

    @Select("SELECT COUNT(*) FROM shipment WHERE status IN ('PENDING','PICKED')")
    long pendingShipments();

    @Select(
            "SELECT COUNT(*) FROM inventory i JOIN product p ON p.id=i.product_id WHERE"
                + " i.on_hand-i.reserved<p.safety_stock AND p.active=TRUE")
    long lowStock();

    @Select(
            "SELECT COALESCE(SUM(amount-paid),0) FROM settlement WHERE kind IN"
                + " ('RECEIVABLE','SUPPLIER_REFUND')")
    BigDecimal receivable();

    @Select(
            "SELECT COALESCE(SUM(amount-paid),0) FROM settlement WHERE kind IN"
                + " ('PAYABLE','CUSTOMER_REFUND')")
    BigDecimal payable();

    @Select(
            "SELECT COALESCE(SUM(total),0) FROM sales_order WHERE shipped_at>=#{from} AND"
                + " shipped_at<#{to}")
    BigDecimal salesInRange(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Select(
            "SELECT COALESCE(SUM(amount),0) FROM after_sale WHERE received_at>=#{from} AND"
                + " received_at<#{to}")
    BigDecimal returnsInRange(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Select(
            "SELECT COALESCE(SUM(amount),0) FROM goods_receipt WHERE created_at>=#{from} AND"
                + " created_at<#{to}")
    BigDecimal purchasesInRange(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Select(
            "SELECT COALESCE(SUM(amount),0) FROM purchase_return WHERE created_at>=#{from} AND"
                + " created_at<#{to}")
    BigDecimal purchaseReturnsInRange(
            @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Select(
            "SELECT l.sku,l.product_name,SUM(l.qty) qty,SUM(l.qty*l.price) amount FROM sales_line l"
                + " JOIN sales_order o ON o.id=l.order_id WHERE o.shipped_at>=#{from} AND"
                + " o.shipped_at<#{to} GROUP BY l.sku,l.product_name ORDER BY amount DESC LIMIT 20")
    List<ProductSalesVO> topProducts(
            @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Select(
            "SELECT status,COUNT(*) qty FROM sales_order WHERE created_at>=#{from} AND"
                + " created_at<#{to} GROUP BY status")
    List<StatusCountVO> orderStatuses(
            @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Select(
            "SELECT COALESCE(SUM(on_hand),0) on_hand,COALESCE(SUM(reserved),0)"
                + " reserved,COALESCE(SUM(on_hand-reserved),0) available FROM inventory")
    InventoryTotalsVO inventoryTotals();
}
