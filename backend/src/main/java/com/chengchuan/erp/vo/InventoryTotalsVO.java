package com.chengchuan.erp.vo;

import lombok.Data;

@Data
public class InventoryTotalsVO {
    private Long onHand, reserved, available;
}
