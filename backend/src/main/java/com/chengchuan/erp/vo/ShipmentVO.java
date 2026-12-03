package com.chengchuan.erp.vo;

import com.chengchuan.erp.entity.*;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class ShipmentVO extends Shipment {
    private String orderNo;
    private String address;
    private BigDecimal orderTotal;
    private String channelName;
    private String warehouseName;
    private List<SalesLine> lines;
    private List<TrackingEvent> tracking;
    private List<AuditLog> timeline;
}
