package com.chengchuan.erp.vo;

import com.chengchuan.erp.entity.AuditLog;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class DashboardVO {
    private BigDecimal netSales, receivable, payable;
    private long pendingOrders, pendingShipments, lowStock;
    private List<TrendVO> trend;
    private List<OrderVO> recentOrders;
    private List<AuditLog> recentActivity;
}
