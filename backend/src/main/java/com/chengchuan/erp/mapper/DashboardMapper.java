package com.chengchuan.erp.mapper;

import org.apache.ibatis.annotations.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public interface DashboardMapper {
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

}
