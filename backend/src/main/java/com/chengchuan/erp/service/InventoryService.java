package com.chengchuan.erp.service;

import com.chengchuan.erp.dto.*;
import com.chengchuan.erp.vo.ActionResult;

public interface InventoryService {
    void change(
            long warehouseId,
            long productId,
            int handDelta,
            int reservedDelta,
            String action,
            String sourceNo,
            String reason);

    ActionResult count(InventoryCountRequest request, String key);

    ActionResult transfer(InventoryTransferRequest request, String key);
}
